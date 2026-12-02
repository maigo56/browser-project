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
import io.dcloud.uniapp.extapi.reLaunch as uni_reLaunch
import io.dcloud.uniapp.extapi.removeStorageSync as uni_removeStorageSync
import io.dcloud.uniapp.extapi.showModal as uni_showModal
import io.dcloud.uniapp.extapi.showToast as uni_showToast
open class GenPagesMineMine : BasePage {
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
        var setup: (__props: GenPagesMineMine) -> Any? = fun(__props): Any? {
            val __ins = getCurrentInstance()!!
            val _ctx = __ins.proxy as GenPagesMineMine
            val _cache = __ins.renderCache
            val notificationEnabled = ref(true)
            fun gen_handleTabChange_fn(index: Number) {
                console.log("切换到标签页:", index)
            }
            val handleTabChange = ::gen_handleTabChange_fn
            fun gen_editProfile_fn() {
                uni_showToast(ShowToastOptions(title = "编辑个人资料", icon = "none"))
            }
            val editProfile = ::gen_editProfile_fn
            fun gen_viewMyTasks_fn() {
                uni_showToast(ShowToastOptions(title = "查看我的任务", icon = "none"))
            }
            val viewMyTasks = ::gen_viewMyTasks_fn
            fun gen_viewMyProjects_fn() {
                uni_showToast(ShowToastOptions(title = "查看我的项目", icon = "none"))
            }
            val viewMyProjects = ::gen_viewMyProjects_fn
            fun gen_viewMyAchievements_fn() {
                uni_showToast(ShowToastOptions(title = "查看我的成就", icon = "none"))
            }
            val viewMyAchievements = ::gen_viewMyAchievements_fn
            fun gen_viewTasks_fn() {
                uni_showToast(ShowToastOptions(title = "查看任务", icon = "none"))
            }
            val viewTasks = ::gen_viewTasks_fn
            fun gen_viewProjects_fn() {
                uni_showToast(ShowToastOptions(title = "查看项目", icon = "none"))
            }
            val viewProjects = ::gen_viewProjects_fn
            fun gen_viewApprovals_fn() {
                uni_showToast(ShowToastOptions(title = "查看审批", icon = "none"))
            }
            val viewApprovals = ::gen_viewApprovals_fn
            fun gen_viewAttendance_fn() {
                uni_showToast(ShowToastOptions(title = "查看考勤", icon = "none"))
            }
            val viewAttendance = ::gen_viewAttendance_fn
            fun gen_viewSecurity_fn() {
                uni_showToast(ShowToastOptions(title = "账户安全设置", icon = "none"))
            }
            val viewSecurity = ::gen_viewSecurity_fn
            fun gen_viewNotification_fn() {
                console.log("通知设置:", notificationEnabled.value)
            }
            val viewNotification = ::gen_viewNotification_fn
            fun gen_viewPrivacy_fn() {
                uni_showToast(ShowToastOptions(title = "隐私设置", icon = "none"))
            }
            val viewPrivacy = ::gen_viewPrivacy_fn
            fun gen_viewAbout_fn() {
                uni_showToast(ShowToastOptions(title = "关于我们", icon = "none"))
            }
            val viewAbout = ::gen_viewAbout_fn
            fun gen_feedback_fn() {
                uni_showToast(ShowToastOptions(title = "意见反馈", icon = "none"))
            }
            val feedback = ::gen_feedback_fn
            fun gen_logout_fn() {
                uni_showModal(ShowModalOptions(title = "退出登录", content = "确定要退出登录吗？", confirmText = "确定", cancelText = "取消", success = fun(res) {
                    if (res.confirm) {
                        uni_removeStorageSync("token")
                        uni_reLaunch(ReLaunchOptions(url = "/pages/login/login"))
                    }
                }
                ))
            }
            val logout = ::gen_logout_fn
            return fun(): Any? {
                val _component_up_avatar = resolveEasyComponent("up-avatar", GenUniModulesUviewUltraComponentsUpAvatarUpAvatarClass)
                val _component_up_button = resolveEasyComponent("up-button", GenUniModulesUviewUltraComponentsUpButtonUpButtonClass)
                val _component_up_card = resolveEasyComponent("up-card", GenUniModulesUviewUltraComponentsUpCardUpCardClass)
                val _component_up_icon = resolveEasyComponent("up-icon", GenUniModulesUviewUltraComponentsUpIconUpIconClass)
                val _component_up_cell = resolveEasyComponent("up-cell", GenUniModulesUviewUltraComponentsUpCellUpCellClass)
                val _component_up_cell_group = resolveEasyComponent("up-cell-group", GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroupClass)
                val _component_up_switch = resolveEasyComponent("up-switch", GenUniModulesUviewUltraComponentsUpSwitchUpSwitchClass)
                return _cE("view", _uM("class" to "page-container"), _uA(
                    _cV(_component_up_card, _uM("class" to "user-card"), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                        return _uA(
                            _cE("view", _uM("class" to "user-info"), _uA(
                                _cV(_component_up_avatar, _uM("size" to 120, "src" to "/static/logo.png", "class" to "user-avatar")),
                                _cE("view", _uM("class" to "user-details"), _uA(
                                    _cE("text", _uM("class" to "user-name"), "用户名称"),
                                    _cE("text", _uM("class" to "user-job"), "前端开发工程师")
                                )),
                                _cV(_component_up_button, _uM("type" to "primary", "size" to "small", "plain" to "", "onClick" to editProfile), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                    return _uA(
                                        " 编辑资料 "
                                    )
                                }
                                ), "_" to 1))
                            )),
                            _cE("view", _uM("class" to "user-stats"), _uA(
                                _cE("view", _uM("class" to "stat-item", "onClick" to viewMyTasks), _uA(
                                    _cE("text", _uM("class" to "stat-number"), "24"),
                                    _cE("text", _uM("class" to "stat-label"), "我的任务")
                                )),
                                _cE("view", _uM("class" to "stat-divider")),
                                _cE("view", _uM("class" to "stat-item", "onClick" to viewMyProjects), _uA(
                                    _cE("text", _uM("class" to "stat-number"), "8"),
                                    _cE("text", _uM("class" to "stat-label"), "我的项目")
                                )),
                                _cE("view", _uM("class" to "stat-divider")),
                                _cE("view", _uM("class" to "stat-item", "onClick" to viewMyAchievements), _uA(
                                    _cE("text", _uM("class" to "stat-number"), "15"),
                                    _cE("text", _uM("class" to "stat-label"), "我的成就")
                                ))
                            ))
                        )
                    }
                    ), "_" to 1)),
                    _cE("scroll-view", _uM("class" to "content", "scroll-y" to ""), _uA(
                        _cE("view", _uM("class" to "menu-section"), _uA(
                            _cE("text", _uM("class" to "section-title"), "工作管理"),
                            _cV(_component_up_cell_group, null, _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cV(_component_up_cell, _uM("title" to "我的任务", "value" to "查看", "onClick" to viewTasks), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                        return _uA(
                                            _cE("view", _uM("slot" to "icon"), _uA(
                                                _cV(_component_up_icon, _uM("name" to "task", "size" to "28rpx", "color" to "#007AFF"))
                                            ))
                                        )
                                    }
                                    ), "_" to 1)),
                                    _cV(_component_up_cell, _uM("title" to "我的项目", "value" to "查看", "onClick" to viewProjects), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                        return _uA(
                                            _cE("view", _uM("slot" to "icon"), _uA(
                                                _cV(_component_up_icon, _uM("name" to "folder", "size" to "28rpx", "color" to "#34C759"))
                                            ))
                                        )
                                    }
                                    ), "_" to 1)),
                                    _cV(_component_up_cell, _uM("title" to "我的审批", "value" to "查看", "onClick" to viewApprovals), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                        return _uA(
                                            _cE("view", _uM("slot" to "icon"), _uA(
                                                _cV(_component_up_icon, _uM("name" to "check-circle", "size" to "28rpx", "color" to "#FF9500"))
                                            ))
                                        )
                                    }
                                    ), "_" to 1)),
                                    _cV(_component_up_cell, _uM("title" to "我的考勤", "value" to "查看", "onClick" to viewAttendance), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                        return _uA(
                                            _cE("view", _uM("slot" to "icon"), _uA(
                                                _cV(_component_up_icon, _uM("name" to "clock", "size" to "28rpx", "color" to "#5856D6"))
                                            ))
                                        )
                                    }
                                    ), "_" to 1))
                                )
                            }
                            ), "_" to 1))
                        )),
                        _cE("view", _uM("class" to "menu-section"), _uA(
                            _cE("text", _uM("class" to "section-title"), "个人设置"),
                            _cV(_component_up_cell_group, null, _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cV(_component_up_cell, _uM("title" to "账户安全", "value" to "设置", "onClick" to viewSecurity), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                        return _uA(
                                            _cE("view", _uM("slot" to "icon"), _uA(
                                                _cV(_component_up_icon, _uM("name" to "shield", "size" to "28rpx", "color" to "#FF3B30"))
                                            ))
                                        )
                                    }
                                    ), "_" to 1)),
                                    _cV(_component_up_cell, _uM("title" to "通知设置", "onClick" to viewNotification), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                        return _uA(
                                            _cE("view", _uM("slot" to "icon"), _uA(
                                                _cV(_component_up_icon, _uM("name" to "bell", "size" to "28rpx", "color" to "#00C7BE"))
                                            )),
                                            _cV(_component_up_switch, _uM("slot" to "right", "modelValue" to notificationEnabled.value, "onUpdate:modelValue" to fun(`$event`: Boolean){
                                                notificationEnabled.value = `$event`
                                            }
                                            ), null, 8, _uA(
                                                "modelValue",
                                                "onUpdate:modelValue"
                                            ))
                                        )
                                    }
                                    ), "_" to 1)),
                                    _cV(_component_up_cell, _uM("title" to "隐私设置", "value" to "设置", "onClick" to viewPrivacy), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                        return _uA(
                                            _cE("view", _uM("slot" to "icon"), _uA(
                                                _cV(_component_up_icon, _uM("name" to "lock", "size" to "28rpx", "color" to "#FF2D55"))
                                            ))
                                        )
                                    }
                                    ), "_" to 1)),
                                    _cV(_component_up_cell, _uM("title" to "关于我们", "value" to "v1.0.0", "onClick" to viewAbout), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                        return _uA(
                                            _cE("view", _uM("slot" to "icon"), _uA(
                                                _cV(_component_up_icon, _uM("name" to "info-circle", "size" to "28rpx", "color" to "#8E8E93"))
                                            ))
                                        )
                                    }
                                    ), "_" to 1))
                                )
                            }
                            ), "_" to 1))
                        )),
                        _cE("view", _uM("class" to "action-section"), _uA(
                            _cV(_component_up_button, _uM("type" to "primary", "class" to "action-button", "onClick" to feedback), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cV(_component_up_icon, _uM("name" to "chat", "size" to "24rpx", "slot" to "icon")),
                                    " 意见反馈 "
                                )
                            }
                            ), "_" to 1)),
                            _cV(_component_up_button, _uM("type" to "warning", "class" to "action-button", "onClick" to logout), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                                return _uA(
                                    _cV(_component_up_icon, _uM("name" to "logout", "size" to "24rpx", "slot" to "icon")),
                                    " 退出登录 "
                                )
                            }
                            ), "_" to 1))
                        ))
                    )),
                    _cV(unref(GenComponentsTabbarTabbarClass), _uM("current" to 2, "onChange" to handleTabChange))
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
                return _uM("page-container" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "flexDirection" to "column", "backgroundColor" to "#F5F5F5", "paddingTop" to "24rpx", "paddingRight" to "24rpx", "paddingBottom" to "100rpx", "paddingLeft" to "24rpx")), "user-card" to _pS(_uM("marginBottom" to "24rpx", "borderTopLeftRadius" to "16rpx", "borderTopRightRadius" to "16rpx", "borderBottomRightRadius" to "16rpx", "borderBottomLeftRadius" to "16rpx", "overflow" to "hidden")), "user-info" to _pS(_uM("flexDirection" to "row", "alignItems" to "center", "paddingTop" to "32rpx", "paddingRight" to "32rpx", "paddingBottom" to "24rpx", "paddingLeft" to "32rpx")), "user-avatar" to _pS(_uM("marginRight" to "24rpx")), "user-details" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%")), "user-name" to _pS(_uM("fontSize" to "32rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "8rpx")), "user-job" to _pS(_uM("fontSize" to "24rpx", "color" to "#666666")), "user-stats" to _pS(_uM("flexDirection" to "row", "borderTopWidth" to "1rpx", "borderTopStyle" to "solid", "borderTopColor" to "#F0F0F0", "paddingTop" to "24rpx", "marginTop" to "8rpx")), "stat-item" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "alignItems" to "center", "paddingTop" to "16rpx", "paddingRight" to 0, "paddingBottom" to "16rpx", "paddingLeft" to 0)), "stat-number" to _pS(_uM("fontSize" to "28rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "4rpx")), "stat-label" to _pS(_uM("fontSize" to "20rpx", "color" to "#666666")), "stat-divider" to _pS(_uM("width" to "1rpx", "height" to "40rpx", "backgroundColor" to "#F0F0F0", "marginTop" to 0, "marginRight" to "16rpx", "marginBottom" to 0, "marginLeft" to "16rpx")), "content" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%")), "menu-section" to _pS(_uM("marginBottom" to "32rpx")), "section-title" to _pS(_uM("fontSize" to "28rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "16rpx", "paddingLeft" to "8rpx", "borderLeftWidth" to "4rpx", "borderLeftStyle" to "solid", "borderLeftColor" to "#007AFF")), "action-section" to _pS(_uM("flexDirection" to "row", "justifyContent" to "space-between", "marginBottom" to "32rpx")), "action-button" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "marginTop" to 0, "marginRight" to "8rpx", "marginBottom" to 0, "marginLeft" to "8rpx", "height" to "80rpx", "fontSize" to "28rpx")))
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
