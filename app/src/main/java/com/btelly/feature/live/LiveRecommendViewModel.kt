package com.btelly.feature.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.btelly.core.common.log.AppLog
import com.btelly.model.live.LiveFollowPage
import com.btelly.model.live.LiveListWrapper
import com.btelly.model.live.LiveRoomModule
import com.btelly.model.live.LiveRoomWrapper
import com.btelly.repository.LiveRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LiveRecommendViewModel(
    private val liveRepository: LiveRepository
) : ViewModel() {
    private var lastLoadedAt = 0L

    enum class LiveRecommendStatus {
        Idle,
        Content,
        Empty,
        Error
    }

    private val _recommendData = MutableStateFlow<LiveListWrapper?>(null)
    val recommendData: StateFlow<LiveListWrapper?> = _recommendData.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _status = MutableStateFlow(LiveRecommendStatus.Idle)
    val status: StateFlow<LiveRecommendStatus> = _status.asStateFlow()

    fun loadData(forceRefresh: Boolean = false) {
        if (_loading.value && !forceRefresh) {
            AppLog.d("LivePerf", "LiveRecommendVM.loadData: 已在加载中, 跳过")
            return
        }

        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            _status.value = LiveRecommendStatus.Idle

            val t0 = System.currentTimeMillis()
            AppLog.d("LivePerf", "LiveRecommendVM.loadData: 开始请求推荐数据, forceRefresh=$forceRefresh")

            val (recommendResult, followPage) = coroutineScope {
                val recDeferred = async { liveRepository.getLiveRecommend(forceRefresh = forceRefresh) }
                val followDeferred = async {
                    runCatching { liveRepository.getLiveFollowList(page = 1, pageSize = 29).getOrNull() }.getOrNull()
                }
                recDeferred.await() to followDeferred.await()
            }

            recommendResult.fold(
                onSuccess = { rawData ->
                    val data = mergeRealtimeFollowSection(rawData, followPage)
                    val elapsed = System.currentTimeMillis() - t0
                    AppLog.d("LivePerf", "LiveRecommendVM.loadData: 推荐数据返回, 耗时=${elapsed}ms, " +
                        "recommendRoomCount=${data.recommendRoomList?.size ?: 0}, " +
                        "sectionCount=${data.roomList?.size ?: 0}")
                    _recommendData.value = data
                    lastLoadedAt = System.currentTimeMillis()
                    val hasContent = hasContent(data)
                    _status.value = if (hasContent) {
                        LiveRecommendStatus.Content
                    } else {
                        LiveRecommendStatus.Empty
                    }
                },
                onFailure = { exception ->
                    AppLog.e("LivePerf", "LiveRecommendVM.loadData: 失败, 耗时=${System.currentTimeMillis() - t0}ms, ${exception.message}")
                    _recommendData.value = null
                    _error.value = exception.message
                    _status.value = LiveRecommendStatus.Error
                }
            )

            _loading.value = false
        }
    }

    /**
     * B 站推荐首页接口（index/getList）边缘缓存较长，其中的「我的关注」常滞后显示已关播主播。
     * 这里只要实时关注接口（user/following）返回成功，就用严格 liveStatus == 1（正在直播）的
     * 实时结果强制覆盖「我的关注」模块，已下播或切入轮播的主播立即移出开播栏。
     */
    private fun mergeRealtimeFollowSection(
        data: LiveListWrapper,
        followPage: LiveFollowPage?
    ): LiveListWrapper {
        val existing = data.roomList.orEmpty()
        if (followPage == null) {
            return data
        }

        val nonFollowSections = existing.filterNot {
            it.moduleInfo?.title?.contains(LiveRecommendAdapter.FOLLOW_SECTION_TITLE) == true
        }
        val (liveRooms, _) = LiveCategoryFilter.splitFollowRooms(followPage.rooms)
        if (liveRooms.isEmpty() && followPage.rooms.isEmpty()) {
            return data.copy(roomList = nonFollowSections)
        }

        val title = if (liveRooms.isNotEmpty()) {
            LiveRecommendAdapter.FOLLOW_SECTION_TITLE
        } else {
            "${LiveRecommendAdapter.FOLLOW_SECTION_TITLE}（暂无开播）"
        }
        val followWrapper = LiveRoomWrapper(
            list = liveRooms,
            moduleInfo = LiveRoomModule(
                id = 0,
                title = title,
                link = "follow"
            )
        )
        return data.copy(roomList = listOf(followWrapper) + nonFollowSections)
    }

    private fun hasContent(data: LiveListWrapper): Boolean {
        return data.recommendRoomList.orEmpty().isNotEmpty() || data.roomList.orEmpty().any {
            it.list.orEmpty().isNotEmpty()
        }
    }

    fun shouldRefresh(ttlMs: Long): Boolean {
        if (_recommendData.value == null) {
            return true
        }
        return System.currentTimeMillis() - lastLoadedAt >= ttlMs
    }
}
