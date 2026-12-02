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
open class GenUniModulesUviewUltraComponentsUpIconUpIcon : VueComponent {
    constructor(__ins: ComponentInternalInstance) : super(__ins) {
        onCreated(fun() {}, __ins)
        onCreated(fun() {}, __ins)
        onCreated(fun() {}, __ins)
    }
    @Suppress("UNUSED_PARAMETER", "UNUSED_VARIABLE")
    override fun `$render`(): Any? {
        val _ctx = this
        val _cache = this.`$`.renderCache
        return _cE("view", _uM("class" to _nC(_uA(
            "up-icon",
            _uA(
                "up-icon--" + _ctx.labelPos
            )
        )), "onClick" to _ctx.clickHandler), _uA(
            if (isTrue(_ctx.isImg)) {
                _cE("image", _uM("key" to 0, "class" to "up-icon__img", "src" to _ctx.name, "mode" to _ctx.imgMode, "style" to _nS(_uA(
                    _ctx.imgStyle,
                    _ctx.addStyle(_ctx.customStyle)
                ))), null, 12, _uA(
                    "src",
                    "mode"
                ))
            } else {
                _cE("text", _uM("key" to 1, "class" to _nC(_uA(
                    "up-icon__icon",
                    _ctx.uClasses
                )), "style" to _nS(_uA(
                    _ctx.iconStyle,
                    _ctx.addStyle(_ctx.customStyle)
                )), "hover-class" to _ctx.hoverClass), _tD(_ctx.icon), 15, _uA(
                    "hover-class"
                ))
            }
            ,
            if (_ctx.label !== "") {
                _cE("text", _uM("key" to 2, "class" to "up-icon__label", "style" to _nS(_uM("color" to _ctx.labelColor, "fontSize" to _ctx.addUnit(_ctx.labelSize), "marginLeft" to if (_ctx.labelPos == "right") {
                    _ctx.addUnit(_ctx.space)
                } else {
                    0
                }, "marginTop" to if (_ctx.labelPos == "bottom") {
                    _ctx.addUnit(_ctx.space)
                } else {
                    0
                }, "marginRight" to if (_ctx.labelPos == "left") {
                    _ctx.addUnit(_ctx.space)
                } else {
                    0
                }, "marginBottom" to if (_ctx.labelPos == "top") {
                    _ctx.addUnit(_ctx.space)
                } else {
                    0
                }))), _tD(_ctx.label), 5)
            } else {
                _cC("v-if", true)
            }
        ), 10, _uA(
            "onClick"
        ))
    }
    open var customStyle: Any by `$props`
    open var customClass: String by `$props`
    open var url: String by `$props`
    open var linkType: String by `$props`
    open var name: String by `$props`
    open var color: String by `$props`
    open var size: Any by `$props`
    open var bold: Boolean by `$props`
    open var index: String by `$props`
    open var hoverClass: String by `$props`
    open var customPrefix: String by `$props`
    open var label: String by `$props`
    open var labelPos: String by `$props`
    open var labelSize: String by `$props`
    open var labelColor: String by `$props`
    open var space: String by `$props`
    open var imgMode: String by `$props`
    open var width: String by `$props`
    open var height: String by `$props`
    open var top: String by `$props`
    open var stop: Boolean by `$props`
    open var parent: ComponentPublicInstance? by `$data`
    open var parentData: UTSJSONObject by `$data`
    open var children: UTSArray<ComponentPublicInstance> by `$data`
    open var childrenRefs: UTSArray<String> by `$data`
    open var uClasses: Any by `$data`
    open var iconStyle: Any by `$data`
    open var isImg: Boolean by `$data`
    open var imgStyle: Any by `$data`
    open var icon: String by `$data`
    @Suppress("USELESS_CAST")
    override fun data(): Map<String, Any?> {
        return _uM("parent" to null as ComponentPublicInstance?, "parentData" to UTSJSONObject(), "children" to _uA<ComponentPublicInstance>(), "childrenRefs" to _uA<String>(), "uClasses" to computed<Any>(fun(): Any {
            var classes: UTSArray<String> = _uA()
            classes.push(this.customPrefix + "-" + this.name)
            if (this.customPrefix == "upicon") {
                classes.push("up-iconfont")
            } else {
                classes.push(this.customPrefix)
            }
            var types: UTSArray<String>? = `default`.getArray("type") as UTSArray<String>
            if (this.`$props`["color"].toString() != "" && types != null && types?.includes(this.`$props`["color"].toString()) as Boolean) {
                classes.push("up-icon__icon--" + this.`$props`["color"].toString())
            }
            return classes.join(" ")
        }
        ), "iconStyle" to computed<Any>(fun(): Any {
            var style: UTSJSONObject = _uO("fontSize" to uni.UNIBD0D0E1.addUnit(this.`$props`["size"].toString()), "lineHeight" to uni.UNIBD0D0E1.addUnit(this.`$props`["size"].toString()), "fontWeight" to if ((this.`$props`["bold"] as Boolean)) {
                "bold"
            } else {
                "normal"
            }
            , "top" to uni.UNIBD0D0E1.addUnit(this.`$props`["top"]))
            var types: UTSArray<String>? = `default`.getArray("type") as UTSArray<String>
            if (this.`$props`["color"].toString() != "" && types != null && !types.includes(this.`$props`["color"].toString())) {
                style["color"] = this.`$props`["color"].toString()
            }
            return style
        }
        ), "isImg" to computed<Boolean>(fun(): Boolean {
            return this.`$props`["name"].toString().indexOf("/") != -1
        }
        ), "imgStyle" to computed<Any>(fun(): Any {
            var style: UTSJSONObject = UTSJSONObject()
            style["width"] = if (this.`$props`["width"] != "") {
                uni.UNIBD0D0E1.addUnit(this.`$props`["width"])
            } else {
                uni.UNIBD0D0E1.addUnit(this.`$props`["size"]!!!!.toString())
            }
            style["height"] = if (this.`$props`["height"] != "") {
                uni.UNIBD0D0E1.addUnit(this.`$props`["height"])
            } else {
                uni.UNIBD0D0E1.addUnit(this.`$props`["size"]!!!!.toString())
            }
            return style
        }
        ), "icon" to computed<String>(fun(): String {
            if (this.customPrefix !== "upicon") {
                return ""
            }
            if (default__4["upicon-" + this.`$props`["name"]] != null) {
                return default__4["upicon-" + this.`$props`["name"]] as String
            } else {
                return this.`$props`["name"].toString()
            }
        }
        ))
    }
    open fun `$upAddUnit`(kVal: Any?, unit: String? = ""): String {
        return uni.UNIBD0D0E1.addUnit(kVal, unit)
    }
    open fun `$upAddStyle`(customStyle: Any, target: String = "object"): Any {
        return uni.UNIBD0D0E1.addStyle(customStyle, target)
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
    open var addStyle = ::gen_addStyle_fn
    open fun gen_addStyle_fn(kVal: Any): Any {
        return uni.UNIBD0D0E1.addStyle(kVal)
    }
    open var addUnit = ::gen_addUnit_fn
    open fun gen_addUnit_fn(kVal: Any): String {
        return uni.UNIBD0D0E1.addUnit(kVal)
    }
    open var clickHandler = ::gen_clickHandler_fn
    open fun gen_clickHandler_fn(e: UniPointerEvent) {
        this.`$emit`("click", this.`$props`["index"])
        if (this.`$props`["stop"] as Boolean) {
            this.`$callMethod`("preventEvent", e)
        }
    }
    companion object {
        var name = "up-icon"
        val styles: Map<String, Map<String, Map<String, Any>>> by lazy {
            _nCS(_uA(
                styles0
            ))
        }
        val styles0: Map<String, Map<String, Map<String, Any>>>
            get() {
                return _uM("u-empty" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "u-empty__wrap" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "u-tabs" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "u-tabs__wrapper" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "u-tabs__wrapper__scroll-view-wrapper" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "u-tabs__wrapper__scroll-view" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "u-tabs__wrapper__nav" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "u-tabs__wrapper__nav__line" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-empty" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-empty__wrap" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-tabs" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-tabs__wrapper" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-tabs__wrapper__scroll-view-wrapper" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-tabs__wrapper__scroll-view" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-tabs__wrapper__nav" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-tabs__wrapper__nav__line" to _pS(_uM("display" to "flex", "flexDirection" to "column", "flexShrink" to 0, "flexGrow" to 0, "flexBasis" to "auto", "alignItems" to "stretch", "alignContent" to "flex-start")), "up-icon" to _pS(_uM("display" to "flex", "alignItems" to "center")), "up-icon--left" to _pS(_uM("flexDirection" to "row-reverse", "alignItems" to "center")), "up-icon--right" to _pS(_uM("flexDirection" to "row", "alignItems" to "center")), "up-icon--top" to _pS(_uM("flexDirection" to "column-reverse", "justifyContent" to "center")), "up-icon--bottom" to _pS(_uM("flexDirection" to "column", "justifyContent" to "center")), "up-icon__icon" to _pS(_uM("fontFamily" to "iconfont", "position" to "relative")), "up-icon__icon--primary" to _pS(_uM("color" to "#007AFF")), "up-icon__icon--success" to _pS(_uM("color" to "#34C759")), "up-icon__icon--error" to _pS(_uM("color" to "#FF3B30")), "up-icon__icon--warning" to _pS(_uM("color" to "#FF9500")), "up-icon__icon--info" to _pS(_uM("color" to "#8E8E93")), "up-icon__img" to _pS(_uM("height" to "auto")), "up-icon__label" to _pS(_uM("lineHeight" to 1)))
            }
        var inheritAttrs = true
        var inject: Map<String, Map<String, Any?>> = _uM()
        var emits: Map<String, Any?> = _uM("click" to null)
        var props = _nP(_uM("customStyle" to _uM("type" to _uA(
            "Object",
            "String"
        ), "default" to UTSJSONObject()), "customClass" to _uM("type" to "String", "default" to ""), "url" to _uM("type" to "String", "default" to ""), "linkType" to _uM("type" to "String", "default" to "navigateTo"), "name" to _uM("type" to "String", "default" to crtProp__1["name"]), "color" to _uM("type" to "String", "default" to crtProp__1["color"]), "size" to _uM("type" to _uA(
            "String",
            "Number"
        ), "default" to crtProp__1["size"]), "bold" to _uM("type" to "Boolean", "default" to crtProp__1["bold"]), "index" to _uM("type" to _uA(
            "String"
        ), "default" to crtProp__1["index"]), "hoverClass" to _uM("type" to "String", "default" to crtProp__1["hoverClass"]), "customPrefix" to _uM("type" to "String", "default" to crtProp__1["customPrefix"]), "label" to _uM("type" to _uA(
            "String"
        ), "default" to crtProp__1["label"]), "labelPos" to _uM("type" to "String", "default" to crtProp__1["labelPos"]), "labelSize" to _uM("type" to _uA(
            "String"
        ), "default" to crtProp__1["labelSize"]), "labelColor" to _uM("type" to "String", "default" to crtProp__1["labelColor"]), "space" to _uM("type" to _uA(
            "String"
        ), "default" to crtProp__1["space"]), "imgMode" to _uM("type" to "String", "default" to crtProp__1["imgMode"]), "width" to _uM("type" to _uA(
            "String"
        ), "default" to crtProp__1["width"]), "height" to _uM("type" to _uA(
            "String"
        ), "default" to crtProp__1["height"]), "top" to _uM("type" to _uA(
            "String"
        ), "default" to crtProp__1["top"]), "stop" to _uM("type" to "Boolean", "default" to crtProp__1["stop"])))
        var propsNeedCastKeys = _uA(
            "customStyle",
            "customClass",
            "url",
            "linkType",
            "name",
            "color",
            "size",
            "bold",
            "index",
            "hoverClass",
            "customPrefix",
            "label",
            "labelPos",
            "labelSize",
            "labelColor",
            "space",
            "imgMode",
            "width",
            "height",
            "top",
            "stop"
        )
        var components: Map<String, CreateVueComponent> = _uM()
    }
}
