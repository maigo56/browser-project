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
import io.dcloud.uniapp.extapi.getStorageSync as uni_getStorageSync
import io.dcloud.uniapp.extapi.reLaunch as uni_reLaunch
import io.dcloud.uniapp.extapi.setStorageSync as uni_setStorageSync
import io.dcloud.uniapp.extapi.showToast as uni_showToast
open class GenPagesLoginLogin : BasePage {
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
        var setup: (__props: GenPagesLoginLogin) -> Any? = fun(__props): Any? {
            val __ins = getCurrentInstance()!!
            val _ctx = __ins.proxy as GenPagesLoginLogin
            val _cache = __ins.renderCache
            fun gen_onBackPress_fn(): Boolean {
                return true
            }
            val onBackPress = ::gen_onBackPress_fn
            val isLoading = ref(false)
            val DEFAULT_TOKEN = "default_token_123456"
            val loginType = ref<String>("oneClick")
            val username = ref("")
            val password = ref("")
            fun gen_checkOneClickLoginSupport_fn() {
                console.log("支持登录功能")
            }
            val checkOneClickLoginSupport = ::gen_checkOneClickLoginSupport_fn
            fun gen_checkLoginStatus_fn() {
                val token = uni_getStorageSync("token")
                if (token != null && token != "") {
                    uni_reLaunch(ReLaunchOptions(url = "/pages/index/index"))
                }
            }
            val checkLoginStatus = ::gen_checkLoginStatus_fn
            fun gen_toggleLoginType_fn() {
                loginType.value = if (loginType.value === "oneClick") {
                    "password"
                } else {
                    "oneClick"
                }
            }
            val toggleLoginType = ::gen_toggleLoginType_fn
            fun gen_oneClickLogin_fn(): UTSPromise<Unit> {
                return wrapUTSPromise(suspend {
                        isLoading.value = true
                        try {
                            val token = DEFAULT_TOKEN
                            console.log("登录成功，token:", token)
                            uni_setStorageSync("token", token)
                            uni_showToast(ShowToastOptions(title = "登录成功", icon = "success"))
                            uni_reLaunch(ReLaunchOptions(url = "/pages/index/index"))
                        }
                         catch (error: Throwable) {
                            uni_showToast(ShowToastOptions(title = "登录失败：" + JSON.stringify(error), icon = "none"))
                        }
                         finally {
                            isLoading.value = false
                        }
                })
            }
            val oneClickLogin = ::gen_oneClickLogin_fn
            fun gen_passwordLogin_fn(): UTSPromise<Unit> {
                return wrapUTSPromise(suspend w1@{
                        if (username.value == null || username.value.length == 0 || password.value == null || password.value.length == 0) {
                            uni_showToast(ShowToastOptions(title = "请输入账号和密码", icon = "none"))
                            return@w1
                        }
                        isLoading.value = true
                        try {
                            if (username.value.length > 0 && password.value.length > 0) {
                                val token = DEFAULT_TOKEN
                                console.log("账号密码登录成功，token:", token)
                                uni_setStorageSync("token", token)
                                uni_showToast(ShowToastOptions(title = "登录成功", icon = "success"))
                                uni_reLaunch(ReLaunchOptions(url = "/pages/index/index"))
                            } else {
                                uni_showToast(ShowToastOptions(title = "账号或密码错误", icon = "none"))
                            }
                        }
                         catch (error: Throwable) {
                            uni_showToast(ShowToastOptions(title = "登录失败：" + JSON.stringify(error), icon = "none"))
                        }
                         finally {
                            isLoading.value = false
                        }
                })
            }
            val passwordLogin = ::gen_passwordLogin_fn
            fun gen_handleLogin_fn(): UTSPromise<Unit> {
                return wrapUTSPromise(suspend w1@{
                        if (isLoading.value) {
                            return@w1
                        }
                        if (loginType.value === "oneClick") {
                            await(oneClickLogin())
                        } else {
                            await(passwordLogin())
                        }
                })
            }
            val handleLogin = ::gen_handleLogin_fn
            onMounted(fun(){
                checkOneClickLoginSupport()
                checkLoginStatus()
            }
            )
            return fun(): Any? {
                val _component_up_button = resolveEasyComponent("up-button", GenUniModulesUviewUltraComponentsUpButtonUpButtonClass)
                return _cE("view", _uM("class" to "login-container"), _uA(
                    _cE("image", _uM("class" to "logo", "src" to "/static/logo_bg1.png")),
                    _cE("text", _uM("class" to "app-name"), "应用名称"),
                    _cE("text", _uM("class" to "slogan"), _tD(if (loginType.value === "oneClick") {
                        "一键登录"
                    } else {
                        "账号密码登录"
                    }
                    ), 1),
                    if (loginType.value === "password") {
                        _cE("view", _uM("key" to 0, "class" to "form-container"), _uA(
                            _cE("view", _uM("class" to "input-group"), _uA(
                                _cE("input", _uM("class" to "input-field", "modelValue" to username.value, "onInput" to fun(`$event`: UniInputEvent){
                                    username.value = `$event`.detail.value
                                }, "placeholder" to "请输入账号", "placeholder-class" to "input-placeholder"), null, 40, _uA(
                                    "modelValue",
                                    "onInput"
                                ))
                            )),
                            _cE("view", _uM("class" to "input-group"), _uA(
                                _cE("input", _uM("class" to "input-field", "modelValue" to password.value, "onInput" to fun(`$event`: UniInputEvent){
                                    password.value = `$event`.detail.value
                                }, "type" to "password", "placeholder" to "请输入密码", "placeholder-class" to "input-placeholder"), null, 40, _uA(
                                    "modelValue",
                                    "onInput"
                                ))
                            ))
                        ))
                    } else {
                        _cC("v-if", true)
                    }
                    ,
                    _cV(_component_up_button, _uM("class" to "login-btn", "onClick" to handleLogin, "loading" to isLoading.value, "loading-text" to "登录中..."), _uM("default" to withSlotCtx(fun(): UTSArray<Any> {
                        return _uA(
                            _tD(if (loginType.value === "oneClick") {
                                "一键登录"
                            } else {
                                "登录"
                            }
                            )
                        )
                    }
                    ), "_" to 1), 8, _uA(
                        "loading"
                    )),
                    _cE("view", _uM("class" to "switch-login"), _uA(
                        _cE("text", _uM("class" to "switch-text", "onClick" to toggleLoginType), _tD(if (loginType.value === "oneClick") {
                            "使用账号密码登录"
                        } else {
                            "使用一键登录"
                        }
                        ), 1)
                    ))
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
                return _uM("login-container" to _pS(_uM("flexGrow" to 1, "flexShrink" to 1, "flexBasis" to "0%", "flexDirection" to "column", "alignItems" to "center", "justifyContent" to "center", "paddingTop" to 0, "paddingRight" to "40rpx", "paddingBottom" to 0, "paddingLeft" to "40rpx", "backgroundColor" to "#ffffff")), "logo" to _pS(_uM("height" to "200rpx", "width" to "200rpx", "marginBottom" to "40rpx")), "app-name" to _pS(_uM("fontSize" to "32rpx", "fontWeight" to "bold", "color" to "#333333", "marginBottom" to "20rpx")), "slogan" to _pS(_uM("fontSize" to "24rpx", "color" to "#666666", "marginBottom" to "60rpx")), "form-container" to _pS(_uM("width" to "100%", "marginBottom" to "40rpx")), "input-group" to _pS(_uM("width" to "100%", "marginBottom" to "24rpx")), "input-field" to _pS(_uM("width" to "100%", "height" to "88rpx", "paddingTop" to 0, "paddingRight" to "24rpx", "paddingBottom" to 0, "paddingLeft" to "24rpx", "borderTopWidth" to "1rpx", "borderRightWidth" to "1rpx", "borderBottomWidth" to "1rpx", "borderLeftWidth" to "1rpx", "borderTopStyle" to "solid", "borderRightStyle" to "solid", "borderBottomStyle" to "solid", "borderLeftStyle" to "solid", "borderTopColor" to "#e5e5e5", "borderRightColor" to "#e5e5e5", "borderBottomColor" to "#e5e5e5", "borderLeftColor" to "#e5e5e5", "borderTopLeftRadius" to "8rpx", "borderTopRightRadius" to "8rpx", "borderBottomRightRadius" to "8rpx", "borderBottomLeftRadius" to "8rpx", "fontSize" to "28rpx", "backgroundColor" to "#f8f8f8")), "input-placeholder" to _pS(_uM("color" to "#999999")), "login-btn" to _pS(_uM("width" to "100%", "height" to "88rpx", "marginBottom" to "30rpx")), "switch-login" to _pS(_uM("marginBottom" to "40rpx")), "switch-text" to _pS(_uM("fontSize" to "24rpx", "color" to "#007AFF")), "agreement" to _pS(_uM("flexDirection" to "row", "alignItems" to "center", "justifyContent" to "center", "flexWrap" to "wrap")), "agreement-text" to _pS(_uM("fontSize" to "20rpx", "color" to "#999999", "marginTop" to 0, "marginRight" to "4rpx", "marginBottom" to 0, "marginLeft" to "4rpx")), "agreement-link" to _pS(_uM("fontSize" to "20rpx", "color" to "#007AFF", "marginTop" to 0, "marginRight" to "4rpx", "marginBottom" to 0, "marginLeft" to "4rpx")))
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
