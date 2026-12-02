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
import io.dcloud.uniapp.extapi.switchTab as uni_switchTab
open class GenPagesIndexIndex : BasePage {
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
        var setup: (__props: GenPagesIndexIndex) -> Any? = fun(__props): Any? {
            val __ins = getCurrentInstance()!!
            val _ctx = __ins.proxy as GenPagesIndexIndex
            val _cache = __ins.renderCache
            val currentDate = ref("")
            val functions = _uA(
                FunctionItem(name = "打卡", icon = "clock", color = "#007AFF"),
                FunctionItem(name = "任务", icon = "task", color = "#34C759"),
                FunctionItem(name = "审批", icon = "check-circle", color = "#FF9500"),
                FunctionItem(name = "报表", icon = "bar-chart", color = "#FF3B30"),
                FunctionItem(name = "日程", icon = "calendar", color = "#5856D6"),
                FunctionItem(name = "文档", icon = "document", color = "#00C7BE"),
                FunctionItem(name = "聊天", icon = "chat", color = "#FF2D55"),
                FunctionItem(name = "更多", icon = "more", color = "#8E8E93")
            ) as UTSArray<FunctionItem>
            val notices = _uA<UTSJSONObject>(object : UTSJSONObject() {
                var title = "新任务分配"
                var content = "您有一个新的工作任务需要处理"
                var time = "10:30"
            }, object : UTSJSONObject() {
                var title = "审批通过"
                var content = "您的请假申请已通过审批"
                var time = "09:15"
            }, object : UTSJSONObject() {
                var title = "系统通知"
                var content = "系统将于今晚进行维护升级"
                var time = "08:00"
            })
            val stats = _uA<UTSJSONObject>(object : UTSJSONObject() {
                var value = "12"
                var label = "待办任务"
            }, object : UTSJSONObject() {
                var value = "85%"
                var label = "完成率"
            }, object : UTSJSONObject() {
                var value = "3"
                var label = "新消息"
            })
            fun gen_handleTabChange_fn(index: Number) {
                console.log("切换到标签页:", index)
            }
            val handleTabChange = ::gen_handleTabChange_fn
            fun gen_handleFunctionClick_fn(item: FunctionItem) {
                console.log("点击功能:", item.name)
                uni_showToast(ShowToastOptions(title = "功能开发中", icon = "none"))
            }
            val handleFunctionClick = ::gen_handleFunctionClick_fn
            fun gen_startWork_fn() {
                uni_showToast(ShowToastOptions(title = "开始工作", icon = "success"))
            }
            val startWork = ::gen_startWork_fn
            fun gen_checkRecord_fn() {
                uni_switchTab(SwitchTabOptions(url = "/pages/record/record"))
            }
            val checkRecord = ::gen_checkRecord_fn
            fun gen_getCurrentDate_fn(): String {
                val date = Date()
                val year = date.getFullYear()
                val month = date.getMonth() + 1
                val day = date.getDate()
                val weekdays = _uA(
                    "周日",
                    "周一",
                    "周二",
                    "周三",
                    "周四",
                    "周五",
                    "周六"
                )
                val weekday = weekdays[date.getDay()]
                return "" + year + "年" + month + "月" + day + "日 " + weekday
            }
            val getCurrentDate = ::gen_getCurrentDate_fn
            onMounted(fun(){
                currentDate.value = getCurrentDate()
            }
            )
            return fun(): Any? {
                val _component_up_icon = resolveEasyComponent("up-icon", GenUniModulesUviewUltraComponentsUpIconUpIconClass)
                val _component_up_card = resolveEasyComponent("up-card", GenUniModulesUviewUltraComponentsUpCardUpCardClass)
                val _component_up_grid_item = resolveEasyComponent("up-grid-item", GenUniModulesUviewUltraComponentsUpGridItemUpGridItemClass)
                val _component_up_grid = resolveEasyComponent("up-grid", GenUniModulesUviewUltraComponentsUpGridUpGridClass)
                val _component_up_button = resolveEasyComponent("up-button", GenUniModulesUviewUltraComponentsUpButtonUpButtonClass)
                val _component_up_cell = resolveEasyComponent("up-cell", GenUniModulesUviewUltraComponentsUpCellUpCellClass)
                val _component_up_cell_group = resolveEasyComponent("up-cell-group", GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroupClass)
                return _cE("view", _uM("class" to "page-container"), _uA(
                    _cE("view", _uM("class" to "header"), _uA(
                        _cE("text", _uM("class" to "header-title"), "首页"),
                        _cV(_component_up_icon, _uM("name" to "search", "size" to "32rpx", "class" to "header-icon"))
                    )),
                    _cE("scroll-view", _uM("class" to "content", "scroll-y" to ""), _uA(
                        _cV(_component_up_card, _uM("class" to "welcome-card"), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                            return _uA(
                                _cE("view", _uM("class" to "welcome-content"), _uA(
                                    _cE("image", _uM("class" to "logo", "src" to "/static/logo.png")),
                                    _cE("view", _uM("class" to "welcome-text"), _uA(
                                        _cE("text", _uM("class" to "welcome-title"), "欢迎回来！"),
                                        _cE("text", _uM("class" to "welcome-desc"), "今天是 " + _tD(currentDate.value), 1)
                                    ))
                                ))
                            )
                        }
                        ), "_" to 1)),
                        _cE("view", _uM("class" to "section"), _uA(
                            _cE("text", _uM("class" to "section-title"), "快捷功能"),
                            _cV(_component_up_grid, _uM("col" to 4, "border" to false, "class" to "function-grid"), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cE(Fragment, null, RenderHelpers.renderList(functions, fun(item, index, __index, _cached): Any {
                                        return _cV(_component_up_grid_item, _uM("key" to index, "onClick" to fun(){
                                            handleFunctionClick(item)
                                        }
                                        ), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                            return _uA(
                                                _cE("view", _uM("class" to "grid-item"), _uA(
                                                    _cV(_component_up_icon, _uM("name" to item.icon, "size" to "48rpx", "color" to item.color), null, 8, _uA(
                                                        "name",
                                                        "color"
                                                    )),
                                                    _cE("text", _uM("class" to "grid-text"), _tD(item.name), 1)
                                                ))
                                            )
                                        }
                                        ), "_" to 2), 1032, _uA(
                                            "onClick"
                                        ))
                                    }
                                    ), 64)
                                )
                            }
                            ), "_" to 1))
                        )),
                        _cE("view", _uM("class" to "action-section"), _uA(
                            _cV(_component_up_button, _uM("type" to "primary", "class" to "action-button", "onClick" to startWork), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cV(_component_up_icon, _uM("name" to "play-circle", "size" to "28rpx", "slot" to "icon")),
                                    " 开始工作 "
                                )
                            }
                            ), "_" to 1)),
                            _cV(_component_up_button, _uM("type" to "success", "class" to "action-button", "onClick" to checkRecord), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cV(_component_up_icon, _uM("name" to "list", "size" to "28rpx", "slot" to "icon")),
                                    " 查看记录 "
                                )
                            }
                            ), "_" to 1))
                        )),
                        _cE("view", _uM("class" to "section"), _uA(
                            _cE("text", _uM("class" to "section-title"), "最新通知"),
                            _cV(_component_up_cell_group, null, _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cE(Fragment, null, RenderHelpers.renderList(notices, fun(notice, index, __index, _cached): Any {
                                        return _cV(_component_up_cell, _uM("key" to index, "title" to notice["title"], "value" to notice["time"]), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                            return _uA(
                                                _cE("text", _uM("class" to "notice-desc"), _tD(notice["content"]), 1)
                                            )
                                        }
                                        ), "_" to 2), 1032, _uA(
                                            "title",
                                            "value"
                                        ))
                                    }
                                    ), 64)
                                )
                            }
                            ), "_" to 1))
                        )),
                        _cE("view", _uM("class" to "stats-section"), _uA(
                            _cE(Fragment, null, RenderHelpers.renderList(stats, fun(stat, index, __index, _cached): Any {
                                return _cV(_component_up_card, _uM("key" to index, "class" to "stat-card"), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                    return _uA(
                                        _cE("text", _uM("class" to "stat-value"), _tD(stat["value"]), 1),
                                        _cE("text", _uM("class" to "stat-label"), _tD(stat["label"]), 1)
                                    )
                                }
                                ), "_" to 2), 1024)
                            }
                            ), 64)
                        ))
                    )),
                    _cV(unref(GenComponentsTabbarTabbarClass), _uM("current" to 0, "onChange" to handleTabChange))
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
                return _uM("page-container" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "flexDirection" to "column", "backgroundColor" to "#F5F5F5", "paddingBottom" to "100rpx")), "header" to _pS(_uM("height" to "100rpx", "flexDirection" to "row", "alignItems" to "center", "justifyContent" to "space-between", "paddingTop" to 0, "paddingRight" to "32rpx", "paddingBottom" to 0, "paddingLeft" to "32rpx", "backgroundColor" to "#FFFFFF", "borderBottomWidth" to "1rpx", "borderBottomStyle" to "solid", "borderBottomColor" to "#F0F0F0")), "header-title" to _pS(_uM("fontSize" to "32rpx", "fontWeight" to "bold", "color" to "#333333")), "header-icon" to _pS(_uM("color" to "#666666")), "content" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "paddingTop" to "24rpx", "paddingRight" to "24rpx", "paddingBottom" to "24rpx", "paddingLeft" to "24rpx")), "welcome-card" to _pS(_uM("marginBottom" to "24rpx", "borderTopLeftRadius" to "16rpx", "borderTopRightRadius" to "16rpx", "borderBottomRightRadius" to "16rpx", "borderBottomLeftRadius" to "16rpx", "overflow" to "hidden")), "welcome-content" to _pS(_uM("flexDirection" to "row", "alignItems" to "center", "paddingTop" to "32rpx", "paddingRight" to "32rpx", "paddingBottom" to "32rpx", "paddingLeft" to "32rpx")), "logo" to _pS(_uM("height" to "120rpx", "width" to "120rpx", "marginRight" to "32rpx")), "welcome-text" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%")), "welcome-title" to _pS(_uM("fontSize" to "32rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "8rpx")), "welcome-desc" to _pS(_uM("fontSize" to "24rpx", "color" to "#666666")), "section" to _pS(_uM("marginBottom" to "32rpx")), "section-title" to _pS(_uM("fontSize" to "28rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "16rpx", "paddingLeft" to "8rpx", "borderLeftWidth" to "4rpx", "borderLeftStyle" to "solid", "borderLeftColor" to "#007AFF")), "function-grid" to _pS(_uM("backgroundColor" to "#FFFFFF", "borderTopLeftRadius" to "16rpx", "borderTopRightRadius" to "16rpx", "borderBottomRightRadius" to "16rpx", "borderBottomLeftRadius" to "16rpx", "overflow" to "hidden")), "grid-item" to _pS(_uM("flexDirection" to "column", "alignItems" to "center", "justifyContent" to "center", "paddingTop" to "24rpx", "paddingRight" to 0, "paddingBottom" to "24rpx", "paddingLeft" to 0)), "grid-text" to _pS(_uM("fontSize" to "20rpx", "color" to "#666666", "marginTop" to "12rpx")), "action-section" to _pS(_uM("flexDirection" to "row", "justifyContent" to "space-between", "marginBottom" to "32rpx")), "action-button" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "marginTop" to 0, "marginRight" to "8rpx", "marginBottom" to 0, "marginLeft" to "8rpx", "height" to "80rpx", "fontSize" to "28rpx")), "stat-section" to _pS(_uM("flexDirection" to "row", "justifyContent" to "space-between", "marginBottom" to "32rpx")), "stat-card" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "marginTop" to 0, "marginRight" to "8rpx", "marginBottom" to 0, "marginLeft" to "8rpx", "paddingTop" to "32rpx", "paddingRight" to 0, "paddingBottom" to "32rpx", "paddingLeft" to 0, "alignItems" to "center")), "stat-value" to _pS(_uM("fontSize" to "36rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "8rpx")), "stat-label" to _pS(_uM("fontSize" to "20rpx", "color" to "#666666")))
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
