@file:Suppress("UNCHECKED_CAST", "USELESS_CAST", "INAPPLICABLE_JVM_NAME", "UNUSED_ANONYMOUS_PARAMETER", "NAME_SHADOWING", "UNNECESSARY_NOT_NULL_ASSERTION")
package uni.UNIBD0D0E1
import io.dcloud.uniapp.*
import io.dcloud.uniapp.extapi.*
import io.dcloud.uniapp.framework.*
import io.dcloud.uniapp.runtime.*
import io.dcloud.uniapp.vue.*
import io.dcloud.uniapp.vue.shared.*
import io.dcloud.uts.*
import io.dcloud.uts.Map
import io.dcloud.uts.Set
import io.dcloud.uts.UTSAndroid
import kotlin.properties.Delegates
import io.dcloud.uniapp.extapi.showToast as uni_showToast
open class GenPagesRecordRecord : BasePage {
    constructor(__ins: ComponentInternalInstance, __renderer: String?) : super(__ins, __renderer) {
        onLoad(fun(_: OnLoadOptions) {}, __ins)
        onCreated(fun() {}, __ins)
        onReachBottom(fun() {}, __ins)
    }
    open var customStyle: Any by `$props`
    open var customClass: String by `$props`
    open var url: String by `$props`
    open var linkType: String by `$props`
    open var parent: ComponentPublicInstance? by `$data`
    open var parentData: UTSJSONObject by `$data`
    open var children: UTSArray<ComponentPublicInstance> by `$data`
    open var childrenRefs: UTSArray<String> by `$data`
    @Suppress("USELESS_CAST")
    override fun data(): Map<String, Any?> {
        return _uM("parent" to null as ComponentPublicInstance?, "parentData" to UTSJSONObject(), "children" to _uA<ComponentPublicInstance>(), "childrenRefs" to _uA<String>())
    }
    open fun `$upAddUnit`(kVal: Any?, unit: String? = ""): String {
        return addUnit(kVal, unit)
    }
    open fun `$upAddStyle`(customStyle: Any, target: String = "object"): Any {
        return addStyle(customStyle, target)
    }
    open var bem = ::gen_bem_fn
    open fun gen_bem_fn(name: String, fixed: UTSArray<String>, change: UTSArray<UTSArray<Any>>): String {
        return uni.UNIBD0D0E1.bem(name, fixed, change)
    }
    open fun openPage(urlKey: String = "url"): Unit {}
    open fun `$uGetRect`(selector: String, all: Boolean = false): UTSPromise<NodeInfo> {
        return uni.UNIBD0D0E1.upGetRect(selector, all, this)
    }
    open fun upGetRect(selector: String, all: Boolean = false): UTSPromise<NodeInfo> {
        return uni.UNIBD0D0E1.upGetRect(selector, all, this)
    }
    open var getChildIndex = ::gen_getChildIndex_fn
    open fun gen_getChildIndex_fn(ins: ComponentPublicInstance): Number {
        var index: Number = -1
        if (this.parent != null) {
            (this.parent!!!!.`$data`["children"] as UTSArray<ComponentPublicInstance>).forEach(fun(child: ComponentPublicInstance, idx: Number){
                if (child == ins) {
                    index = idx
                }
            }
            )
        }
        return index
    }
    open var getParent = ::gen_getParent_fn
    open fun gen_getParent_fn(name: String): ComponentPublicInstance? {
        var parent = this.`$parent`
        while(parent != null){
            if (parent.`$options`["name"] != name) {
                parent = parent.`$parent`
            } else {
                break
            }
        }
        return parent
    }
    open var addChild = ::gen_addChild_fn
    open fun gen_addChild_fn(ins: ComponentPublicInstance): Unit {
        var exist = false
        var childs: UTSArray<ComponentPublicInstance> = this.children
        childs.map(fun(child: ComponentPublicInstance){
            if (ins == child) {
                exist = true
            }
        }
        )
        if (exist == false) {
            this.children.push(ins)
        }
    }
    open var addChildRef = ::gen_addChildRef_fn
    open fun gen_addChildRef_fn(str: String): Unit {
        var index = this.childrenRefs.indexOf("str")
        if (index <= -1) {
            this.childrenRefs.push(str)
        }
    }
    open fun getParentData(parentName: String, refMode: Boolean = false): Any {
        var parent = this.getParent(parentName)
        this.parent = parent
        if (parent != null) {
            if (parent?.`$data` != null && parent?.`$data`?.get("children") != null) {
                if (refMode) {
                    parent?.`$callMethod`("addChildRef", this.`$data`["refstr"])
                } else {
                    parent?.`$callMethod`("addChild", this)
                }
            }
            UTSJSONObject.keys(this.parentData).map(fun(key: String){
                if (parent?.`$props` != null && parent?.`$props`?.get(key) != null) {
                    if (this.parentData?.get(key) != null) {
                        this.parentData[key] = parent?.`$props`?.get(key)
                    }
                }
                if (parent?.`$data` != null && parent?.`$data`?.get(key) != null) {
                    if (this.parentData?.get(key) != null) {
                        this.parentData[key] = parent?.`$data`?.get(key)
                    }
                }
            }
            )
        }
        return UTSJSONObject()
    }
    open var preventEvent = ::gen_preventEvent_fn
    open fun gen_preventEvent_fn(e: UniEvent) {
        e.stopPropagation()
    }
    open var noop = ::gen_noop_fn
    open fun gen_noop_fn(e: UniEvent) {
        this.preventEvent(e)
    }
    companion object {
        @Suppress("UNUSED_PARAMETER", "UNUSED_VARIABLE")
        var setup: (__props: GenPagesRecordRecord) -> Any? = fun(__props): Any? {
            val __ins = getCurrentInstance()!!
            val _ctx = __ins.proxy as GenPagesRecordRecord
            val _cache = __ins.renderCache
            val activeTab = ref(0)
            val stats = _uA<UTSJSONObject>(object : UTSJSONObject() {
                var icon = "clock"
                var value = "8"
                var label = "工作时长"
                var color = "#007AFF"
            }, object : UTSJSONObject() {
                var icon = "check-circle"
                var value = "5"
                var label = "完成任务"
                var color = "#34C759"
            }, object : UTSJSONObject() {
                var icon = "list"
                var value = "2"
                var label = "进行中"
                var color = "#FF9500"
            })
            val filterTabs = _uA<UTSJSONObject>(object : UTSJSONObject() {
                var name = "全部"
                var value = "all"
            }, object : UTSJSONObject() {
                var name = "今日"
                var value = "today"
            }, object : UTSJSONObject() {
                var name = "本周"
                var value = "week"
            }, object : UTSJSONObject() {
                var name = "本月"
                var value = "month"
            })
            val records = _uA<UTSJSONObject>(object : UTSJSONObject() {
                var title = "项目需求分析"
                var content = "完成了新功能的需求分析和文档编写"
                var time = "10:30"
                var icon = "document"
                var color = "#007AFF"
                var status = "已完成"
                var statusType = "success"
            }, object : UTSJSONObject() {
                var title = "代码开发"
                var content = "实现了用户登录模块的核心功能"
                var time = "14:20"
                var icon = "code"
                var color = "#34C759"
                var status = "进行中"
                var statusType = "warning"
            }, object : UTSJSONObject() {
                var title = "团队会议"
                var content = "参加了每周的团队进度会议"
                var time = "16:00"
                var icon = "chat"
                var color = "#FF9500"
                var status = "已完成"
                var statusType = "success"
            })
            val timeline = _uA<UTSJSONObject>(object : UTSJSONObject() {
                var time = "09:00"
                var title = "上班打卡"
                var content = "成功打卡，开始一天的工作"
                var status = "success"
            }, object : UTSJSONObject() {
                var time = "10:30"
                var title = "项目需求分析"
                var content = "完成了新功能的需求分析和文档编写"
                var status = "success"
            }, object : UTSJSONObject() {
                var time = "12:00"
                var title = "午餐休息"
                var content = "享受了愉快的午餐时光"
                var status = "info"
            }, object : UTSJSONObject() {
                var time = "14:20"
                var title = "代码开发"
                var content = "实现了用户登录模块的核心功能"
                var status = "warning"
            }, object : UTSJSONObject() {
                var time = "16:00"
                var title = "团队会议"
                var content = "参加了每周的团队进度会议"
                var status = "success"
            })
            fun gen_handleTabChange_fn(index: Number) {
                console.log("切换到标签页:", index)
            }
            val handleTabChange = ::gen_handleTabChange_fn
            fun gen_addRecord_fn() {
                uni_showToast(ShowToastOptions(title = "添加工作记录", icon = "success"))
            }
            val addRecord = ::gen_addRecord_fn
            fun gen_handleFilterChange_fn(index: Number) {
                console.log("切换筛选:", filterTabs[index]["value"])
            }
            val handleFilterChange = ::gen_handleFilterChange_fn
            fun gen_viewRecordDetail_fn(record: RecordItem) {
                console.log("查看记录详情:", record.title)
                uni_showToast(ShowToastOptions(title = "查看记录详情", icon = "none"))
            }
            val viewRecordDetail = ::gen_viewRecordDetail_fn
            return fun(): Any? {
                val _component_up_icon = resolveEasyComponent("up-icon", GenUniModulesUviewUltraComponentsUpIconUpIconClass)
                val _component_up_button = resolveEasyComponent("up-button", GenUniModulesUviewUltraComponentsUpButtonUpButtonClass)
                val _component_up_card = resolveEasyComponent("up-card", GenUniModulesUviewUltraComponentsUpCardUpCardClass)
                val _component_up_tabs = resolveEasyComponent("up-tabs", GenUniModulesUviewUltraComponentsUpTabsUpTabsClass)
                val _component_up_badge = resolveEasyComponent("up-badge", GenUniModulesUviewUltraComponentsUpBadgeUpBadgeClass)
                val _component_up_cell = resolveEasyComponent("up-cell", GenUniModulesUviewUltraComponentsUpCellUpCellClass)
                val _component_up_cell_group = resolveEasyComponent("up-cell-group", GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroupClass)
                val _component_up_empty = resolveEasyComponent("up-empty", GenUniModulesUviewUltraComponentsUpEmptyUpEmptyClass)
                return _cE("view", _uM("class" to "page-container"), _uA(
                    _cE("view", _uM("class" to "header"), _uA(
                        _cE("text", _uM("class" to "header-title"), "工作记录"),
                        _cV(_component_up_button, _uM("type" to "primary", "size" to "small", "plain" to "", "onClick" to addRecord), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                            return _uA(
                                _cV(_component_up_icon, _uM("name" to "plus", "size" to "24rpx", "slot" to "icon")),
                                " 添加 "
                            )
                        }
                        ), "_" to 1))
                    )),
                    _cE("scroll-view", _uM("class" to "content", "scroll-y" to ""), _uA(
                        _cE("view", _uM("class" to "stats-section"), _uA(
                            _cE(Fragment, null, RenderHelpers.renderList(stats, fun(stat, index, __index, _cached): Any {
                                return _cV(_component_up_card, _uM("key" to index, "class" to "stat-card"), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                    return _uA(
                                        _cV(_component_up_icon, _uM("name" to stat["icon"], "size" to "32rpx", "color" to stat["color"], "class" to "stat-icon"), null, 8, _uA(
                                            "name",
                                            "color"
                                        )),
                                        _cE("view", _uM("class" to "stat-content"), _uA(
                                            _cE("text", _uM("class" to "stat-value"), _tD(stat["value"]), 1),
                                            _cE("text", _uM("class" to "stat-label"), _tD(stat["label"]), 1)
                                        ))
                                    )
                                }
                                ), "_" to 2), 1024)
                            }
                            ), 64)
                        )),
                        _cE("view", _uM("class" to "filter-section"), _uA(
                            _cV(_component_up_tabs, _uM("modelValue" to activeTab.value, "onUpdate:modelValue" to fun(`$event`: Number){
                                activeTab.value = `$event`
                            }
                            , "list" to filterTabs, "onChange" to handleFilterChange, "class" to "filter-tabs"), null, 8, _uA(
                                "modelValue",
                                "onUpdate:modelValue"
                            ))
                        )),
                        _cE("view", _uM("class" to "record-section"), _uA(
                            _cE("text", _uM("class" to "section-title"), "今日记录"),
                            _cV(_component_up_cell_group, null, _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cE(Fragment, null, RenderHelpers.renderList(records, fun(record, index, __index, _cached): Any {
                                        return _cV(_component_up_cell, _uM("key" to index, "title" to record["title"], "value" to record["time"], "onClick" to fun(){
                                            viewRecordDetail(record as RecordItem)
                                        }
                                        ), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                            return _uA(
                                                _cE("view", _uM("slot" to "icon"), _uA(
                                                    _cV(_component_up_icon, _uM("name" to record["icon"], "size" to "28rpx", "color" to record["color"]), null, 8, _uA(
                                                        "name",
                                                        "color"
                                                    ))
                                                )),
                                                _cE("text", _uM("class" to "record-desc"), _tD(record["content"]), 1),
                                                _cV(_component_up_badge, _uM("value" to record["status"], "type" to record["statusType"], "class" to "record-badge"), null, 8, _uA(
                                                    "value",
                                                    "type"
                                                ))
                                            )
                                        }
                                        ), "_" to 2), 1032, _uA(
                                            "title",
                                            "value",
                                            "onClick"
                                        ))
                                    }
                                    ), 64)
                                )
                            }
                            ), "_" to 1)),
                            if (records.length === 0) {
                                _cV(_component_up_empty, _uM("key" to 0, "mode" to "list", "text" to "暂无工作记录"))
                            } else {
                                _cC("v-if", true)
                            }
                        )),
                        _cE("view", _uM("class" to "timeline-section"), _uA(
                            _cE("text", _uM("class" to "section-title"), "工作时间轴"),
                            _cE("view", _uM("class" to "timeline"), _uA(
                                _cE(Fragment, null, RenderHelpers.renderList(timeline, fun(item, index, __index, _cached): Any {
                                    return _cE("view", _uM("key" to index, "class" to "timeline-item"), _uA(
                                        _cE("view", _uM("class" to _nC(_uA(
                                            "timeline-node",
                                            item["status"]
                                        ))), null, 2),
                                        if (index < timeline.length - 1) {
                                            _cE("view", _uM("key" to 0, "class" to "timeline-line"))
                                        } else {
                                            _cC("v-if", true)
                                        }
                                        ,
                                        _cE("view", _uM("class" to "timeline-content"), _uA(
                                            _cE("text", _uM("class" to "timeline-time"), _tD(item["time"]), 1),
                                            _cE("text", _uM("class" to "timeline-title"), _tD(item["title"]), 1),
                                            _cE("text", _uM("class" to "timeline-desc"), _tD(item["content"]), 1)
                                        ))
                                    ))
                                }
                                ), 64)
                            ))
                        ))
                    )),
                    _cV(unref(GenComponentsTabbarTabbarClass), _uM("current" to 1, "onChange" to handleTabChange))
                ))
            }
        }
        val styles: Map<String, Map<String, Map<String, Any>>> by lazy {
            _nCS(_uA(
                styles0
            ), _uA(
                GenApp.styles
            ))
        }
        val styles0: Map<String, Map<String, Map<String, Any>>>
            get() {
                return _uM("page-container" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "flexDirection" to "column", "backgroundColor" to "#F5F5F5", "paddingBottom" to "100rpx")), "header" to _pS(_uM("height" to "100rpx", "flexDirection" to "row", "alignItems" to "center", "justifyContent" to "space-between", "paddingTop" to 0, "paddingRight" to "32rpx", "paddingBottom" to 0, "paddingLeft" to "32rpx", "backgroundColor" to "#FFFFFF", "borderBottomWidth" to "1rpx", "borderBottomStyle" to "solid", "borderBottomColor" to "#F0F0F0")), "header-title" to _pS(_uM("fontSize" to "32rpx", "fontWeight" to "bold", "color" to "#333333")), "content" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "paddingTop" to "24rpx", "paddingRight" to "24rpx", "paddingBottom" to "24rpx", "paddingLeft" to "24rpx")), "stats-section" to _pS(_uM("flexDirection" to "row", "justifyContent" to "space-between", "marginBottom" to "24rpx")), "stat-card" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "marginTop" to 0, "marginRight" to "8rpx", "marginBottom" to 0, "marginLeft" to "8rpx", "flexDirection" to "row", "alignItems" to "center", "paddingTop" to "24rpx", "paddingRight" to "24rpx", "paddingBottom" to "24rpx", "paddingLeft" to "24rpx")), "stat-icon" to _pS(_uM("marginRight" to "16rpx")), "stat-content" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%")), "stat-value" to _pS(_uM("fontSize" to "28rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "4rpx")), "stat-label" to _pS(_uM("fontSize" to "20rpx", "color" to "#666666")), "filter-section" to _pS(_uM("marginBottom" to "24rpx")), "filter-tabs" to _pS(_uM("backgroundColor" to "#FFFFFF", "borderTopLeftRadius" to "16rpx", "borderTopRightRadius" to "16rpx", "borderBottomRightRadius" to "16rpx", "borderBottomLeftRadius" to "16rpx", "overflow" to "hidden")), "record-section" to _pS(_uM("marginBottom" to "32rpx")), "section-title" to _pS(_uM("fontSize" to "28rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "16rpx", "paddingLeft" to "8rpx", "borderLeftWidth" to "4rpx", "borderLeftStyle" to "solid", "borderLeftColor" to "#007AFF")), "record-desc" to _pS(_uM("fontSize" to "22rpx", "color" to "#666666", "marginTop" to "8rpx")), "record-badge" to _pS(_uM("marginLeft" to "16rpx")), "timeline-section" to _pS(_uM("marginBottom" to "32rpx")), "timeline" to _pS(_uM("backgroundColor" to "#FFFFFF", "borderTopLeftRadius" to "16rpx", "borderTopRightRadius" to "16rpx", "borderBottomRightRadius" to "16rpx", "borderBottomLeftRadius" to "16rpx", "paddingTop" to "24rpx", "paddingRight" to "24rpx", "paddingBottom" to "24rpx", "paddingLeft" to "24rpx", "overflow" to "hidden")), "timeline-item" to _pS(_uM("flexDirection" to "row", "position" to "relative", "paddingBottom" to "32rpx", "paddingBottom:last-child" to 0)), "timeline-node" to _uM("" to _uM("width" to "20rpx", "height" to "20rpx", "borderTopLeftRadius" to "10rpx", "borderTopRightRadius" to "10rpx", "borderBottomRightRadius" to "10rpx", "borderBottomLeftRadius" to "10rpx", "backgroundColor" to "#007AFF", "marginRight" to "24rpx", "marginTop" to "8rpx", "zIndex" to 2), ".success" to _uM("backgroundColor" to "#34C759"), ".warning" to _uM("backgroundColor" to "#FF9500"), ".info" to _uM("backgroundColor" to "#5856D6")), "timeline-line" to _pS(_uM("position" to "absolute", "left" to "10rpx", "top" to "28rpx", "bottom" to 0, "width" to "2rpx", "backgroundColor" to "#E5E5EA", "zIndex" to 1)), "timeline-content" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%")), "timeline-time" to _pS(_uM("fontSize" to "20rpx", "color" to "#8E8E93", "marginBottom" to "8rpx")), "timeline-title" to _pS(_uM("fontSize" to "24rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "8rpx")), "timeline-desc" to _pS(_uM("fontSize" to "22rpx", "color" to "#666666")))
            }
        var inheritAttrs = true
        var inject: Map<String, Map<String, Any?>> = _uM()
        var emits: Map<String, Any?> = _uM()
        var props = _nP(_uM("customStyle" to _uM("type" to _uA(
            "Object",
            "String"
        ), "default" to UTSJSONObject()), "customClass" to _uM("type" to "String", "default" to ""), "url" to _uM("type" to "String", "default" to ""), "linkType" to _uM("type" to "String", "default" to "navigateTo")))
        var propsNeedCastKeys = _uA(
            "customStyle",
            "customClass",
            "url",
            "linkType"
        )
        var components: Map<String, CreateVueComponent> = _uM()
    }
}
