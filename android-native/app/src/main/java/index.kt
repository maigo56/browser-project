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
import io.dcloud.uniapp.extapi.createSelectorQuery as uni_createSelectorQuery
import io.dcloud.uniapp.extapi.exit as uni_exit
import io.dcloud.uniapp.extapi.getWindowInfo as uni_getWindowInfo
import io.dcloud.uniapp.extapi.showToast as uni_showToast
val runBlock1 = run {
    __uniConfig.getAppStyles = fun(): Map<String, Map<String, Map<String, Any>>> {
        return GenApp.styles
    }
}
var firstBackTime: Number = 0
open class GenApp : BaseApp {
    constructor(__ins: ComponentInternalInstance) : super(__ins) {
        onLaunch(fun(_: OnLaunchOptions) {
            console.log("App Launch")
        }
        , __ins)
        onAppShow(fun(_: OnShowOptions) {
            console.log("App Show")
        }
        , __ins)
        onAppHide(fun() {
            console.log("App Hide")
        }
        , __ins)
        onLastPageBackPress(fun() {
            console.log("App LastPageBackPress")
            if (firstBackTime == 0) {
                uni_showToast(ShowToastOptions(title = "再按一次退出应用", position = "bottom"))
                firstBackTime = Date.now()
                setTimeout(fun(){
                    firstBackTime = 0
                }, 2000)
            } else if (Date.now() - firstBackTime < 2000) {
                firstBackTime = Date.now()
                uni_exit(null)
            }
        }
        , __ins)
        onExit(fun() {
            console.log("App Exit")
        }
        , __ins)
    }
    companion object {
        val styles: Map<String, Map<String, Map<String, Any>>> by lazy {
            _nCS(_uA(
                styles0
            ))
        }
        val styles0: Map<String, Map<String, Map<String, Any>>>
            get() {
                return _uM("uni-row" to _pS(_uM("flexDirection" to "row")), "uni-column" to _pS(_uM("flexDirection" to "column")))
            }
    }
}
val GenAppClass = CreateVueAppComponent(GenApp::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "app", name = "", inheritAttrs = true, inject = Map(), props = Map(), propsNeedCastKeys = _uA(), emits = Map(), components = Map(), styles = GenApp.styles)
}
, fun(instance): GenApp {
    return GenApp(instance)
}
)
fun url(value: String): Boolean {
    return UTSRegExp("^((https|http|ftp|rtsp|mms):\\/\\/)(([0-9a-zA-Z_!~*'().&=+\$%-]+: )?[0-9a-zA-Z_!~*'().&=+\$%-]+@)?(([0-9]{1,3}.){3}[0-9]{1,3}|([0-9a-zA-Z_!~*'()-]+.)*([0-9a-zA-Z][0-9a-zA-Z-]{0,61})?[0-9a-zA-Z].[a-zA-Z]{2,6})(:[0-9]{1,4})?((\\/?)|(\\/[0-9a-zA-Z_!~*'().;?:@&=+\$,%#-]+)+\\/?)\$", "").test(value)
}
fun date(value: Any): Boolean {
    if (value.toString() == "") {
        return false
    }
    var valueStr: String = value.toString()
    if (!number(valueStr)) {
        if (valueStr.length == 10 || valueStr.length == 13) {
            val date = Date(valueStr)
            return !isNaN(date.getTime())
        }
        return false
    }
    if (valueStr.length < 10 || valueStr.length > 19) {
        return false
    }
    val dateRegex = UTSRegExp("^\\d{4}[-\\/]\\d{2}[-\\/]\\d{2}( \\d{1,2}:\\d{2}(:\\d{2})?)?\$", "")
    if (!dateRegex.test(valueStr)) {
        return false
    }
    val dateValue = Date(valueStr)
    return !isNaN(dateValue.getTime())
}
fun number(value: Any): Boolean {
    var str = value.toString()
    return UTSRegExp("^[\\+-]?(\\d+\\.?\\d*|\\.\\d+|\\d\\.\\d+e\\+\\d+)\$", "").test(str)
}
fun empty(value: Any): Boolean {
    when (UTSAndroid.`typeof`(value)) {
        "undefined" -> 
            return true
        "string" -> 
            return value as String == ""
        "boolean" -> 
            return value as Boolean == false
        "number" -> 
            return value as Number == 0
        "object" -> 
            {
                if (UTSArray.isArray(value) && (value as UTSArray<Any>).length == 0) {
                    return true
                }
                return false
            }
    }
    return false
}
fun array(value: Any?): Boolean {
    if (value == null) {
        return false
    }
    if ("object" == UTSAndroid.`typeof`(value)) {
        return value is UTSArray<*>
    } else {
        return false
    }
}
val `default`: UTSJSONObject = object : UTSJSONObject() {
    var v = "4"
    var version = "4"
    var type = _uA(
        "primary",
        "success",
        "info",
        "error",
        "warning"
    )
    var color = object : UTSJSONObject() {
        var `up-primary` = "#2979ff"
        var `up-warning` = "#ff9900"
        var `up-success` = "#19be6b"
        var `up-error` = "#fa3534"
        var `up-info` = "#909399"
        var `up-main-color` = "#303133"
        var `up-content-color` = "#606266"
        var `up-tips-color` = "#909399"
        var `up-light-color` = "#c0c4cc"
    }
    var unit = "px"
}
fun upGetRect(selector: String, all: Boolean = false, comp: Any? = null): UTSPromise<NodeInfo> {
    return UTSPromise(fun(resolve, _reject){
        if (all == true) {
            uni_createSelectorQuery().`in`(comp).select(selector).boundingClientRect(fun(res){
                val nodeInfoArray = res as UTSArray<NodeInfo>
                val nodeInfoArrayItem = nodeInfoArray[0]
                resolve(nodeInfoArrayItem)
            }).exec()
        } else {
            uni_createSelectorQuery().`in`(comp).selectAll(selector).boundingClientRect(fun(res){
                val nodeInfoArray = res as UTSArray<NodeInfo>
                val nodeInfoArrayItem = nodeInfoArray[0]
                resolve(nodeInfoArrayItem)
            }
            ).exec()
        }
    }
    )
}
fun bem(name: String, fixed: UTSArray<String>, change: UTSArray<UTSArray<Any>>): String {
    val prefix = "up-" + name + "--"
    val classes: UTSJSONObject = UTSJSONObject()
    if (fixed.length > 0) {
        fixed.map(fun(item){
            classes[prefix + item] = true
        }
        )
    }
    if (change.length > 0) {
        change.map(fun(item){
            if (item[1] as Boolean) {
                classes[prefix + (item[0] as String)] = item[1] as Boolean
            }
        }
        )
    }
    return UTSJSONObject.keys(classes).join(" ")
}
fun getPx(valueOri: Any, unit: Boolean = false): String {
    var value: String = valueOri.toString()
    if (number(value)) {
        return if (unit) {
            "" + value + "px"
        } else {
            value
        }
    }
    if (UTSRegExp("(rpx|upx)\$", "").test(value)) {}
    return if (unit) {
        "" + value + "px"
    } else {
        value
    }
}
fun sleep(value: Number = 30): UTSPromise<UTSJSONObject> {
    return UTSPromise(fun(resolve, _reject){
        setTimeout(fun(){
            resolve(UTSJSONObject())
        }
        , value)
    }
    )
}
fun getWindowInfo(): GetWindowInfoResult {
    return uni_getWindowInfo()
}
fun random(min: Number, max: Number): Number {
    if (min >= 0 && max > 0 && max >= min) {
        val gab = max - min + 1
        return Math.floor(Math.random() * gab + min)
    }
    return 0
}
fun addStyle(customStyle: Any, target: String = "object"): Any {
    if (empty(customStyle) || UTSAndroid.`typeof`(customStyle) === "object" && target === "object" || target === "string" && UTSAndroid.`typeof`(customStyle) === "string") {
        return customStyle
    }
    if (target === "object") {
        var customStyleStr = JSON.stringify(customStyle)
        customStyleStr = customStyleStr.trim()
        val styleArray = customStyleStr.split(";")
        val style: UTSJSONObject = UTSJSONObject()
        run {
            var i: Number = 0
            while(i < styleArray.length){
                if (styleArray[i] != "") {
                    val item = styleArray[i].split(":")
                    if (item.length > 1) {
                        style[item[0].trim()] = item[1].trim()
                    }
                }
                i++
            }
        }
        return style
    }
    var string = ""
    UTSJSONObject.keys(customStyle as UTSJSONObject).forEach(fun(reassignedKey: String){
        var key = reassignedKey
        key = key.replace(UTSRegExp("([A-Z])", "g"), "-\$1").toLowerCase()
        var kVal = customStyle[key]
        string += "" + key + ": " + kVal + ";"
    }
    )
    return string.trim()
}
fun addUnit(pvalue: Any?, punit: String? = ""): String {
    var value = pvalue
    if (value == "" || value == null) {
        value = "auto"
    }
    var unit = punit
    if (unit == "" || unit == null) {
        unit = `default`["unit"] as String
    }
    var valueStr = value.toString()
    return if (number(valueStr)) {
        "" + valueStr + unit
    } else {
        valueStr
    }
}
fun deepMerge(targetOrigin: Any = UTSJSONObject(), source: Any = UTSJSONObject()): UTSJSONObject {
    var targetJson = JSON.parse(JSON.stringify(targetOrigin)) as UTSJSONObject
    var sourceJson = JSON.parse(JSON.stringify(source)) as UTSJSONObject
    var target: UTSJSONObject = UTSJSONObject()
    target = UTSJSONObject.assign(targetJson, sourceJson)
    return target
}
fun error(err: String): Unit {}
fun timeFormat(dateTime: Any = 0, formatStr: String = "yyyy-mm-dd"): String {
    var date: Any
    if (dateTime == 0) {
        date = Date()
    } else if (UTSRegExp("^\\d{10}\$", "").test(dateTime.toString().trim())) {
        date = Date(parseInt(dateTime.toString()) * 1000)
    } else if (UTSAndroid.`typeof`(dateTime) === "string" && UTSRegExp("^\\d+\$", "").test((dateTime as String).toString().trim())) {
        date = Date(parseInt((dateTime as String).toString()))
    } else {
        date = Date(if (UTSAndroid.`typeof`(dateTime) === "string") {
            (dateTime as String).toString().replace(UTSRegExp("-", "g"), "/")
        } else {
            dateTime.toString()
        }
        )
    }
    val timeSource: UTSJSONObject = UTSJSONObject()
    timeSource["y"] = date.getFullYear().toString()
    timeSource["m"] = (date.getMonth() as Number + 1).toString(10).padStart(2, "0").toString()
    timeSource["d"] = date.getDate().toString().padStart(2, "0").toString()
    timeSource["M"] = date.getMinutes().toString().padStart(2, "0").toString()
    timeSource["h"] = date.getHours().toString().padStart(2, "0").toString()
    timeSource["s"] = date.getSeconds().toString().padStart(2, "0").toString()
    var timeSourceReturn = formatStr
    for(key in resolveUTSKeyIterator(timeSource)){
        val ret = UTSRegExp("" + key + "+").exec(formatStr)
        if (ret != null && ret[0] != null) {
            val beginIndex = if (key === "y" && ret.length == 2) {
                2
            } else {
                0
            }
            if (timeSource[key] != null && key != "") {
                var replaceVal: String = ""
                var timeSourceKey = timeSource.getString(key)
                if (timeSourceKey != null) {
                    replaceVal = timeSourceKey!!!!.slice(beginIndex)
                }
                timeSourceReturn = timeSourceReturn.replace(ret[0].toString(), replaceVal)
            }
        }
    }
    return timeSourceReturn
}
fun priceFormat(numberOri: Any, decimals: Number = 0, decimalPoint: String = ".", thousandsSeparator: String = ","): String {
    var numberStr: String = numberOri.toString()
    var numberNo: Number = parseFloat(("" + numberStr).replace(UTSRegExp("[^0-9+-Ee.]", "g"), ""))
    val n = if (!isFinite(numberNo)) {
        0
    } else {
        numberNo
    }
    val prec: Number = if (!isFinite(decimals)) {
        0
    } else {
        Math.abs(decimals)
    }
    val sep = if ((UTSAndroid.`typeof`(thousandsSeparator) === "undefined")) {
        ","
    } else {
        thousandsSeparator
    }
    val dec = if ((UTSAndroid.`typeof`(decimalPoint) === "undefined")) {
        "."
    } else {
        decimalPoint
    }
    var s: UTSArray<String> = _uA()
    if (prec > 0) {
        s = n.toString(10).split(".")
        s[1] = s[1].slice(0, prec)
    } else {
        s = ("" + Math.round(n)).split(".")
    }
    val re = UTSRegExp("(-?\\d+)(\\d{3})", "")
    while(re.test(s[0])){
        s[0] = s[0].replace(re, "\$1" + sep + "\$2")
    }
    if (s.length > 1) {
        if (s[1].length < prec) {
            s[1] = s[1]
            s[1] += UTSArray(prec - s[1].length + 1).join("0")
        }
    }
    return s.join(dec)
}
val color: UTSJSONObject = object : UTSJSONObject() {
    var primary = "#3c9cff"
    var info = "#909399"
    var `default` = "#909399"
    var warning = "#f9ae3d"
    var error = "#f56c6c"
    var success = "#5ac725"
    var mainColor = "#303133"
    var contentColor = "#606266"
    var tipsColor = "#909399"
    var lightColor = "#c0c4cc"
    var borderColor = "#e4e7ed"
}
val `$up`: UTSJSONObject = object : UTSJSONObject() {
    var addUnit = fun(e: Any, y: String): String {
        return addUnit(e, y)
    }
}
val install = fun(app: VueApp): Unit {
    app.config.globalProperties["\$up"] = true
}
val default__1: UTSJSONObject = _uO("install" to install)
val default__2: UTSJSONObject = object : UTSJSONObject() {
    var button = object : UTSJSONObject() {
        var hairline = false
        var type = "info"
        var size = "normal"
        var shape = "square"
        var plain = false
        var disabled = false
        var loading = false
        var loadingText = ""
        var loadingMode = "spinner"
        var loadingSize: Number = 15
        var openType = ""
        var formType = ""
        var appParameter = ""
        var hoverStopPropagation = true
        var lang = "en"
        var sessionFrom = ""
        var sendMessageTitle = ""
        var sendMessagePath = ""
        var sendMessageImg = ""
        var showMessageCard = false
        var dataName = ""
        var throttleTime: Number = 0
        var hoverStartTime: Number = 0
        var hoverStayTime: Number = 200
        var text = ""
        var icon = ""
        var iconColor = ""
        var color = ""
    }
}
var btnProp = default__2["button"] as UTSJSONObject
fun throttle(func: Function<*>, wait: Number = 500, immediate: Boolean = true): Any {
    return ""
}
val default__3: UTSJSONObject = object : UTSJSONObject() {
    var loadingIcon = object : UTSJSONObject() {
        var show = true
        var color = `default`.getString("color.up-tips-color")
        var textColor = `default`.getString("color.up-tips-color")
        var vertical = false
        var mode = "spinner"
        var size = "24"
        var textSize = "15"
        var text = ""
        var timingFunction = "ease-in-out"
        var duration: Number = 1200
        var inactiveColor = ""
    }
}
var crtProp = default__3["loadingIcon"] as UTSJSONObject
fun colorGradient(startColor: String = "rgb(0, 0, 0)", endColor: String = "rgb(255, 255, 255)", step: Number = 10): UTSArray<String> {
    var startColorRgb = hexToRgb(startColor, false)
    var startRGB: UTSArray<Number> = _uA()
    if (startColorRgb is UTSArray<*>) {
        startRGB = startColorRgb as UTSArray<Number>
        val startR: Number = startRGB[0]
        val startG: Number = startRGB[1]
        val startB: Number = startRGB[2]
        val endRGB: UTSArray<Number> = hexToRgb(endColor, false) as UTSArray<Number>
        val endR: Number = endRGB[0]
        val endG: Number = endRGB[1]
        val endB: Number = endRGB[2]
        val sR = (endR - startR) / step
        val sG = (endG - startG) / step
        val sB = (endB - startB) / step
        val colorArr: UTSArray<String> = _uA()
        run {
            var i: Number = 0
            while(i < step){
                var sr: String = JSON.stringify(Math.round((sR * i + startR)))
                var sg: String = JSON.stringify(Math.round((sG * i + startG)))
                var sb: String = JSON.stringify(Math.round((sB * i + startB)))
                var hex = rgbToHex("rgb(" + sr + "," + sg + "," + sb + ")")
                if (i == 0) {
                    hex = rgbToHex(startColor)
                }
                if (i == step - 1) {
                    hex = rgbToHex(endColor)
                }
                colorArr.push(hex)
                i++
            }
        }
        return colorArr
    }
    return _uA()
}
fun hexToRgb(reassignedSColor: String, str: Boolean = true): Any {
    var sColor = reassignedSColor
    val reg = UTSRegExp("^#([0-9a-fA-f]{3}|[0-9a-fA-f]{6})\$", "")
    sColor = sColor.toLowerCase()
    if (sColor != "" && reg.test(sColor)) {
        if (sColor.length == 4) {
            var sColorNew = "#"
            run {
                var i: Number = 1
                while(i < 4){
                    sColorNew += sColor.slice(i, i + 1).concat(sColor.slice(i, i + 1))
                    i += 1
                }
            }
            sColor = sColorNew
        }
        val sColorChange: UTSArray<Number> = _uA()
        run {
            var i: Number = 1
            while(i < 7){
                sColorChange.push(parseInt("0x" + sColor.slice(i, i + 2)))
                i += 2
            }
        }
        if (str == false) {
            return sColorChange
        }
        var sc0 = JSON.stringify(sColorChange[0])
        var sc1 = JSON.stringify(sColorChange[1])
        var sc2 = JSON.stringify(sColorChange[2])
        return "rgb(" + sc0 + "," + sc1 + "," + sc2 + ")"
    }
    if (UTSRegExp("^(rgb|RGB)", "").test(sColor)) {
        val arr: UTSArray<String> = sColor.replace(UTSRegExp("(?:\\(|\\)|rgb|RGB)*", "g"), "").split(",")
        var arrNumber: UTSArray<Number> = _uA()
        arr.forEach(fun(kVal){
            arrNumber.push(parseInt(kVal))
        }
        )
        return arrNumber
    }
    return sColor
}
fun rgbToHex(rgb: String): String {
    val _this = rgb
    val reg = UTSRegExp("^#([0-9a-fA-f]{3}|[0-9a-fA-f]{6})\$", "")
    if (UTSRegExp("^(rgb|RGB)", "").test(_this)) {
        val aColor: UTSArray<String> = _this.replace(UTSRegExp("(?:\\(|\\)|rgb|RGB)*", "g"), "").split(",")
        var strHex = "#"
        run {
            var i: Number = 0
            while(i < aColor.length){
                var hex = parseInt(aColor[i]).toString(16)
                hex = if (hex.length == 1) {
                    "" + 0 + hex
                } else {
                    hex
                }
                if (hex === "0") {
                    hex += hex
                }
                strHex += hex
                i++
            }
        }
        if (strHex.length != 7) {
            strHex = _this
        }
        return strHex
    } else if (reg.test(_this)) {}
    return _this
}
val GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIconClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon.inject, props = GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon.emits, components = GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon.components, styles = GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon {
    return GenUniModulesUviewUltraComponentsUpLoadingIconUpLoadingIcon(instance)
}
)
val default__4: UTSJSONObject = object : UTSJSONObject() {
    var `upicon-level` = "\ue693"
    var `upicon-column-line` = "\ue68e"
    var `upicon-checkbox-mark` = "\ue807"
    var `uiupiconcon-folder` = "\ue7f5"
    var `upicon-movie` = "\ue7f6"
    var `upicon-star-fill` = "\ue669"
    var `upicon-star` = "\ue65f"
    var `upicon-phone-fill` = "\ue64f"
    var `upicon-phone` = "\ue622"
    var `upicon-apple-fill` = "\ue881"
    var `upicon-chrome-circle-fill` = "\ue885"
    var `upicon-backspace` = "\ue67b"
    var `upicon-attach` = "\ue632"
    var `upicon-cut` = "\ue948"
    var `upicon-empty-car` = "\ue602"
    var `upicon-empty-coupon` = "\ue682"
    var `upicon-empty-address` = "\ue646"
    var `upicon-empty-favor` = "\ue67c"
    var `upicon-empty-permission` = "\ue686"
    var `upicon-empty-news` = "\ue687"
    var `upicon-empty-search` = "\ue664"
    var `upicon-github-circle-fill` = "\ue887"
    var `upicon-rmb` = "\ue608"
    var `upicon-person-delete-fill` = "\ue66a"
    var `upicon-reload` = "\ue788"
    var `upicon-order` = "\ue68f"
    var `upicon-server-man` = "\ue6bc"
    var `upicon-search` = "\ue62a"
    var `upicon-fingerprint` = "\ue955"
    var `upicon-more-dot-fill` = "\ue630"
    var `upicon-scan` = "\ue662"
    var `upicon-share-square` = "\ue60b"
    var `upicon-map` = "\ue61d"
    var `upicon-map-fill` = "\ue64e"
    var `upicon-tags` = "\ue629"
    var `upicon-tags-fill` = "\ue651"
    var `upicon-bookmark-fill` = "\ue63b"
    var `upicon-bookmark` = "\ue60a"
    var `upicon-eye` = "\ue613"
    var `upicon-eye-fill` = "\ue641"
    var `upicon-mic` = "\ue64a"
    var `upicon-mic-off` = "\ue649"
    var `upicon-calendar` = "\ue66e"
    var `upicon-calendar-fill` = "\ue634"
    var `upicon-trash` = "\ue623"
    var `upicon-trash-fill` = "\ue658"
    var `upicon-play-left` = "\ue66d"
    var `upicon-play-right` = "\ue610"
    var `upicon-minus` = "\ue618"
    var `upicon-plus` = "\ue62d"
    var `upicon-info` = "\ue653"
    var `upicon-info-circle` = "\ue7d2"
    var `upicon-info-circle-fill` = "\ue64b"
    var `upicon-question` = "\ue715"
    var `upicon-error` = "\ue6d3"
    var `upicon-close` = "\ue685"
    var `upicon-checkmark` = "\ue6a8"
    var `upicon-android-circle-fill` = "\ue67e"
    var `upicon-android-fill` = "\ue67d"
    var `upicon-ie` = "\ue87b"
    var `upicon-IE-circle-fill` = "\ue889"
    var `upicon-google` = "\ue87a"
    var `upicon-google-circle-fill` = "\ue88a"
    var `upicon-setting-fill` = "\ue872"
    var `upicon-setting` = "\ue61f"
    var `upicon-minus-square-fill` = "\ue855"
    var `upicon-plus-square-fill` = "\ue856"
    var `upicon-heart` = "\ue7df"
    var `upicon-heart-fill` = "\ue851"
    var `upicon-camera` = "\ue7d7"
    var `upicon-camera-fill` = "\ue870"
    var `upicon-more-circle` = "\ue63e"
    var `upicon-more-circle-fill` = "\ue645"
    var `upicon-chat` = "\ue620"
    var `upicon-chat-fill` = "\ue61e"
    var `upicon-bag-fill` = "\ue617"
    var `upicon-bag` = "\ue619"
    var `upicon-error-circle-fill` = "\ue62c"
    var `upicon-error-circle` = "\ue624"
    var `upicon-close-circle` = "\ue63f"
    var `upicon-close-circle-fill` = "\ue637"
    var `upicon-checkmark-circle` = "\ue63d"
    var `upicon-checkmark-circle-fill` = "\ue635"
    var `upicon-question-circle-fill` = "\ue666"
    var `upicon-question-circle` = "\ue625"
    var `upicon-share` = "\ue631"
    var `upicon-share-fill` = "\ue65e"
    var `upicon-shopping-cart` = "\ue621"
    var `upicon-shopping-cart-fill` = "\ue65d"
    var `upicon-bell` = "\ue609"
    var `upicon-bell-fill` = "\ue640"
    var `upicon-list` = "\ue650"
    var `upicon-list-dot` = "\ue616"
    var `upicon-zhihu` = "\ue6ba"
    var `upicon-zhihu-circle-fill` = "\ue709"
    var `upicon-zhifubao` = "\ue6b9"
    var `upicon-zhifubao-circle-fill` = "\ue6b8"
    var `upicon-weixin-circle-fill` = "\ue6b1"
    var `upicon-weixin-fill` = "\ue6b2"
    var `upicon-twitter-circle-fill` = "\ue6ab"
    var `upicon-twitter` = "\ue6aa"
    var `upicon-taobao-circle-fill` = "\ue6a7"
    var `upicon-taobao` = "\ue6a6"
    var `upicon-weibo-circle-fill` = "\ue6a5"
    var `upicon-weibo` = "\ue6a4"
    var `upicon-qq-fill` = "\ue6a1"
    var `upicon-qq-circle-fill` = "\ue6a0"
    var `upicon-moments-circel-fill` = "\ue69a"
    var `upicon-moments` = "\ue69b"
    var `upicon-qzone` = "\ue695"
    var `upicon-qzone-circle-fill` = "\ue696"
    var `upicon-baidu-circle-fill` = "\ue680"
    var `upicon-baidu` = "\ue681"
    var `upicon-facebook-circle-fill` = "\ue68a"
    var `upicon-facebook` = "\ue689"
    var `upicon-car` = "\ue60c"
    var `upicon-car-fill` = "\ue636"
    var `upicon-warning-fill` = "\ue64d"
    var `upicon-warning` = "\ue694"
    var `upicon-clock-fill` = "\ue638"
    var `upicon-clock` = "\ue60f"
    var `upicon-edit-pen` = "\ue612"
    var `upicon-edit-pen-fill` = "\ue66b"
    var `upicon-email` = "\ue611"
    var `upicon-email-fill` = "\ue642"
    var `upicon-minus-circle` = "\ue61b"
    var `upicon-minus-circle-fill` = "\ue652"
    var `upicon-plus-circle` = "\ue62e"
    var `upicon-plus-circle-fill` = "\ue661"
    var `upicon-file-text` = "\ue663"
    var `upicon-file-text-fill` = "\ue665"
    var `upicon-pushpin` = "\ue7e3"
    var `upicon-pushpin-fill` = "\ue86e"
    var `upicon-grid` = "\ue673"
    var `upicon-grid-fill` = "\ue678"
    var `upicon-play-circle` = "\ue647"
    var `upicon-play-circle-fill` = "\ue655"
    var `upicon-pause-circle-fill` = "\ue654"
    var `upicon-pause` = "\ue8fa"
    var `upicon-pause-circle` = "\ue643"
    var `upicon-eye-off` = "\ue648"
    var `upicon-eye-off-outline` = "\ue62b"
    var `upicon-gift-fill` = "\ue65c"
    var `upicon-gift` = "\ue65b"
    var `upicon-rmb-circle-fill` = "\ue657"
    var `upicon-rmb-circle` = "\ue677"
    var `upicon-kefu-ermai` = "\ue656"
    var `upicon-server-fill` = "\ue751"
    var `upicon-coupon-fill` = "\ue8c4"
    var `upicon-coupon` = "\ue8ae"
    var `upicon-integral` = "\ue704"
    var `upicon-integral-fill` = "\ue703"
    var `upicon-home-fill` = "\ue964"
    var `upicon-home` = "\ue965"
    var `upicon-hourglass-half-fill` = "\ue966"
    var `upicon-hourglass` = "\ue967"
    var `upicon-account` = "\ue628"
    var `upicon-plus-people-fill` = "\ue626"
    var `upicon-minus-people-fill` = "\ue615"
    var `upicon-account-fill` = "\ue614"
    var `upicon-thumb-down-fill` = "\ue726"
    var `upicon-thumb-down` = "\ue727"
    var `upicon-thumb-up` = "\ue733"
    var `upicon-thumb-up-fill` = "\ue72f"
    var `upicon-lock-fill` = "\ue979"
    var `upicon-lock-open` = "\ue973"
    var `upicon-lock-opened-fill` = "\ue974"
    var `upicon-lock` = "\ue97a"
    var `upicon-red-packet-fill` = "\ue690"
    var `upicon-photo-fill` = "\ue98b"
    var `upicon-photo` = "\ue98d"
    var `upicon-volume-off-fill` = "\ue659"
    var `upicon-volume-off` = "\ue644"
    var `upicon-volume-fill` = "\ue670"
    var `upicon-volume` = "\ue633"
    var `upicon-red-packet` = "\ue691"
    var `upicon-download` = "\ue63c"
    var `upicon-arrow-up-fill` = "\ue6b0"
    var `upicon-arrow-down-fill` = "\ue600"
    var `upicon-play-left-fill` = "\ue675"
    var `upicon-play-right-fill` = "\ue676"
    var `upicon-rewind-left-fill` = "\ue679"
    var `upicon-rewind-right-fill` = "\ue67a"
    var `upicon-arrow-downward` = "\ue604"
    var `upicon-arrow-leftward` = "\ue601"
    var `upicon-arrow-rightward` = "\ue603"
    var `upicon-arrow-upward` = "\ue607"
    var `upicon-arrow-down` = "\ue60d"
    var `upicon-arrow-right` = "\ue605"
    var `upicon-arrow-left` = "\ue60e"
    var `upicon-arrow-up` = "\ue606"
    var `upicon-skip-back-left` = "\ue674"
    var `upicon-skip-forward-right` = "\ue672"
    var `upicon-rewind-right` = "\ue66f"
    var `upicon-rewind-left` = "\ue671"
    var `upicon-arrow-right-double` = "\ue68d"
    var `upicon-arrow-left-double` = "\ue68c"
    var `upicon-wifi-off` = "\ue668"
    var `upicon-wifi` = "\ue667"
    var `upicon-empty-data` = "\ue62f"
    var `upicon-empty-history` = "\ue684"
    var `upicon-empty-list` = "\ue68b"
    var `upicon-empty-page` = "\ue627"
    var `upicon-empty-order` = "\ue639"
    var `upicon-man` = "\ue697"
    var `upicon-woman` = "\ue69c"
    var `upicon-man-add` = "\ue61c"
    var `upicon-man-add-fill` = "\ue64c"
    var `upicon-man-delete` = "\ue61a"
    var `upicon-man-delete-fill` = "\ue66a"
    var `upicon-zh` = "\ue70a"
    var `upicon-en` = "\ue692"
}
val default__5: UTSJSONObject = object : UTSJSONObject() {
    var icon = object : UTSJSONObject() {
        var name = ""
        var color = `default`.getString("color.up-content-color")
        var size = "16px"
        var bold = false
        var index = ""
        var hoverClass = ""
        var customPrefix = "upicon"
        var label = ""
        var labelPos = "right"
        var labelSize = "15px"
        var labelColor = `default`.getString("color.up-content-color")
        var space = "3px"
        var imgMode = ""
        var width = ""
        var height = ""
        var top = "0"
        var stop = false
    }
}
var crtProp__1 = default__5["icon"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpIconUpIconClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpIconUpIcon::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpIconUpIcon.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpIconUpIcon.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpIconUpIcon.inject, props = GenUniModulesUviewUltraComponentsUpIconUpIcon.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpIconUpIcon.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpIconUpIcon.emits, components = GenUniModulesUviewUltraComponentsUpIconUpIcon.components, styles = GenUniModulesUviewUltraComponentsUpIconUpIcon.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpIconUpIcon {
    return GenUniModulesUviewUltraComponentsUpIconUpIcon(instance)
}
)
val GenUniModulesUviewUltraComponentsUpButtonUpButtonClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpButtonUpButton::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpButtonUpButton.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpButtonUpButton.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpButtonUpButton.inject, props = GenUniModulesUviewUltraComponentsUpButtonUpButton.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpButtonUpButton.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpButtonUpButton.emits, components = GenUniModulesUviewUltraComponentsUpButtonUpButton.components, styles = GenUniModulesUviewUltraComponentsUpButtonUpButton.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpButtonUpButton {
    return GenUniModulesUviewUltraComponentsUpButtonUpButton(instance)
}
)
val GenPagesLoginLoginClass = CreateVueComponent(GenPagesLoginLogin::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "page", name = "", inheritAttrs = GenPagesLoginLogin.inheritAttrs, inject = GenPagesLoginLogin.inject, props = GenPagesLoginLogin.props, propsNeedCastKeys = GenPagesLoginLogin.propsNeedCastKeys, emits = GenPagesLoginLogin.emits, components = GenPagesLoginLogin.components, styles = GenPagesLoginLogin.styles, setup = fun(props: ComponentPublicInstance): Any? {
        return GenPagesLoginLogin.setup(props as GenPagesLoginLogin)
    }
    )
}
, fun(instance, renderer): GenPagesLoginLogin {
    return GenPagesLoginLogin(instance, renderer)
}
)
val GenUniModulesUviewUltraComponentsUpCardUpCardClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpCardUpCard::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpCardUpCard.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpCardUpCard.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpCardUpCard.inject, props = GenUniModulesUviewUltraComponentsUpCardUpCard.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpCardUpCard.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpCardUpCard.emits, components = GenUniModulesUviewUltraComponentsUpCardUpCard.components, styles = GenUniModulesUviewUltraComponentsUpCardUpCard.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpCardUpCard {
    return GenUniModulesUviewUltraComponentsUpCardUpCard(instance)
}
)
val default__6: UTSJSONObject = object : UTSJSONObject() {
    var gridItem = object : UTSJSONObject() {
        var name = null
        var bgColor = "transparent"
    }
}
var crtProp__2 = default__6["gridItem"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpGridItemUpGridItemClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpGridItemUpGridItem::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpGridItemUpGridItem.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpGridItemUpGridItem.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpGridItemUpGridItem.inject, props = GenUniModulesUviewUltraComponentsUpGridItemUpGridItem.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpGridItemUpGridItem.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpGridItemUpGridItem.emits, components = GenUniModulesUviewUltraComponentsUpGridItemUpGridItem.components, styles = GenUniModulesUviewUltraComponentsUpGridItemUpGridItem.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpGridItemUpGridItem {
    return GenUniModulesUviewUltraComponentsUpGridItemUpGridItem(instance)
}
)
val default__7: UTSJSONObject = object : UTSJSONObject() {
    var grid = object : UTSJSONObject() {
        var col: Number = 3
        var border = false
        var align = "left"
    }
}
var crtProp__3 = default__7["grid"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpGridUpGridClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpGridUpGrid::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpGridUpGrid.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpGridUpGrid.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpGridUpGrid.inject, props = GenUniModulesUviewUltraComponentsUpGridUpGrid.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpGridUpGrid.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpGridUpGrid.emits, components = GenUniModulesUviewUltraComponentsUpGridUpGrid.components, styles = GenUniModulesUviewUltraComponentsUpGridUpGrid.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpGridUpGrid {
    return GenUniModulesUviewUltraComponentsUpGridUpGrid(instance)
}
)
val default__8: UTSJSONObject = object : UTSJSONObject() {
    var cell = object : UTSJSONObject() {
        var customClass = ""
        var title = ""
        var label = ""
        var value = ""
        var icon = ""
        var disabled = false
        var border = true
        var center = false
        var url = ""
        var linkType = "navigateTo"
        var clickable = false
        var isLink = false
        var required = false
        var arrowDirection = ""
        var iconStyle = UTSJSONObject()
        var rightIconStyle = UTSJSONObject()
        var rightIcon = "arrow-right"
        var titleStyle = UTSJSONObject()
        var size = ""
        var stop = true
        var name = ""
    }
}
var crtProp__4 = default__8["cell"] as UTSJSONObject
val default__9: UTSJSONObject = object : UTSJSONObject() {
    var line = object : UTSJSONObject() {
        var color = "#d6d7d9"
        var length = "100%"
        var direction = "row"
        var hairline = true
        var margin = "0"
        var dashed = false
    }
}
var crtProp__5 = default__9["line"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpLineUpLineClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpLineUpLine::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpLineUpLine.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpLineUpLine.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpLineUpLine.inject, props = GenUniModulesUviewUltraComponentsUpLineUpLine.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpLineUpLine.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpLineUpLine.emits, components = GenUniModulesUviewUltraComponentsUpLineUpLine.components, styles = GenUniModulesUviewUltraComponentsUpLineUpLine.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpLineUpLine {
    return GenUniModulesUviewUltraComponentsUpLineUpLine(instance)
}
)
val GenUniModulesUviewUltraComponentsUpCellUpCellClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpCellUpCell::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpCellUpCell.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpCellUpCell.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpCellUpCell.inject, props = GenUniModulesUviewUltraComponentsUpCellUpCell.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpCellUpCell.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpCellUpCell.emits, components = GenUniModulesUviewUltraComponentsUpCellUpCell.components, styles = GenUniModulesUviewUltraComponentsUpCellUpCell.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpCellUpCell {
    return GenUniModulesUviewUltraComponentsUpCellUpCell(instance)
}
)
val default__10: UTSJSONObject = object : UTSJSONObject() {
    var cellGroup = object : UTSJSONObject() {
        var title = ""
        var border = true
        var customStyle = UTSJSONObject()
    }
}
var cellGroup = default__10["cellGroup"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroupClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup.inject, props = GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup.emits, components = GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup.components, styles = GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup {
    return GenUniModulesUviewUltraComponentsUpCellGroupUpCellGroup(instance)
}
)
val GenComponentsTabbarTabbarClass = CreateVueComponent(GenComponentsTabbarTabbar::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = "", inheritAttrs = GenComponentsTabbarTabbar.inheritAttrs, inject = GenComponentsTabbarTabbar.inject, props = GenComponentsTabbarTabbar.props, propsNeedCastKeys = GenComponentsTabbarTabbar.propsNeedCastKeys, emits = GenComponentsTabbarTabbar.emits, components = GenComponentsTabbarTabbar.components, styles = GenComponentsTabbarTabbar.styles, setup = fun(props: ComponentPublicInstance): Any? {
        return GenComponentsTabbarTabbar.setup(props as GenComponentsTabbarTabbar)
    }
    )
}
, fun(instance, renderer): GenComponentsTabbarTabbar {
    return GenComponentsTabbarTabbar(instance)
}
)
open class FunctionItem (
    @JsonNotNull
    open var name: String,
    @JsonNotNull
    open var icon: String,
    @JsonNotNull
    open var color: String,
) : UTSObject()
val GenPagesIndexIndexClass = CreateVueComponent(GenPagesIndexIndex::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "page", name = "", inheritAttrs = GenPagesIndexIndex.inheritAttrs, inject = GenPagesIndexIndex.inject, props = GenPagesIndexIndex.props, propsNeedCastKeys = GenPagesIndexIndex.propsNeedCastKeys, emits = GenPagesIndexIndex.emits, components = GenPagesIndexIndex.components, styles = GenPagesIndexIndex.styles, setup = fun(props: ComponentPublicInstance): Any? {
        return GenPagesIndexIndex.setup(props as GenPagesIndexIndex)
    }
    )
}
, fun(instance, renderer): GenPagesIndexIndex {
    return GenPagesIndexIndex(instance, renderer)
}
)
val default__11: UTSJSONObject = object : UTSJSONObject() {
    var tabs = object : UTSJSONObject() {
        var duration: Number = 300
        var list = _uA<UTSJSONObject>()
        var lineColor = color["primary"] as String
        var activeStyle = object : UTSJSONObject() {
            var color = "#303133"
        }
        var inactiveStyle = object : UTSJSONObject() {
            var color = "#606266"
        }
        var lineWidth: Number = 20
        var lineHeight: Number = 3
        var lineBgSize = "cover"
        var itemStyle = object : UTSJSONObject() {
            var height = "44px"
        }
        var scrollable = true
        var current: Number = 0
        var keyName = "name"
        var iconStyle = UTSJSONObject()
    }
}
var crtProps = default__11["tabs"] as UTSJSONObject
val default__12: UTSJSONObject = object : UTSJSONObject() {
    var badge = object : UTSJSONObject() {
        var isDot = false
        var value = ""
        var show = true
        var max: Number = 999
        var type = "error"
        var showZero = false
        var bgColor = ""
        var color = ""
        var shape = "circle"
        var numberType = "overflow"
        var offset = _uA<Number>()
        var inverted = false
        var absolute = false
    }
}
var crtProp__6 = default__12["badge"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpBadgeUpBadgeClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpBadgeUpBadge::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpBadgeUpBadge.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpBadgeUpBadge.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpBadgeUpBadge.inject, props = GenUniModulesUviewUltraComponentsUpBadgeUpBadge.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpBadgeUpBadge.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpBadgeUpBadge.emits, components = GenUniModulesUviewUltraComponentsUpBadgeUpBadge.components, styles = GenUniModulesUviewUltraComponentsUpBadgeUpBadge.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpBadgeUpBadge {
    return GenUniModulesUviewUltraComponentsUpBadgeUpBadge(instance)
}
)
val GenUniModulesUviewUltraComponentsUpTabsUpTabsClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpTabsUpTabs::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpTabsUpTabs.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpTabsUpTabs.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpTabsUpTabs.inject, props = GenUniModulesUviewUltraComponentsUpTabsUpTabs.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpTabsUpTabs.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpTabsUpTabs.emits, components = GenUniModulesUviewUltraComponentsUpTabsUpTabs.components, styles = GenUniModulesUviewUltraComponentsUpTabsUpTabs.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpTabsUpTabs {
    return GenUniModulesUviewUltraComponentsUpTabsUpTabs(instance)
}
)
val default__13: UTSJSONObject = object : UTSJSONObject() {
    var empty = object : UTSJSONObject() {
        var icon = ""
        var text = ""
        var textColor = "#c0c4cc"
        var textSize: Number = 14
        var iconColor = "#c0c4cc"
        var iconSize: Number = 90
        var mode = "data"
        var width: Number = 160
        var height: Number = 160
        var show = true
        var marginTop: Number = 0
    }
}
var emptyProp = default__13["empty"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpEmptyUpEmptyClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpEmptyUpEmpty::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpEmptyUpEmpty.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpEmptyUpEmpty.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpEmptyUpEmpty.inject, props = GenUniModulesUviewUltraComponentsUpEmptyUpEmpty.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpEmptyUpEmpty.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpEmptyUpEmpty.emits, components = GenUniModulesUviewUltraComponentsUpEmptyUpEmpty.components, styles = GenUniModulesUviewUltraComponentsUpEmptyUpEmpty.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpEmptyUpEmpty {
    return GenUniModulesUviewUltraComponentsUpEmptyUpEmpty(instance)
}
)
open class RecordItem (
    @JsonNotNull
    open var title: String,
    @JsonNotNull
    open var content: String,
    @JsonNotNull
    open var time: String,
    @JsonNotNull
    open var icon: String,
    @JsonNotNull
    open var color: String,
    @JsonNotNull
    open var status: String,
    @JsonNotNull
    open var statusType: String,
) : UTSObject()
val GenPagesRecordRecordClass = CreateVueComponent(GenPagesRecordRecord::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "page", name = "", inheritAttrs = GenPagesRecordRecord.inheritAttrs, inject = GenPagesRecordRecord.inject, props = GenPagesRecordRecord.props, propsNeedCastKeys = GenPagesRecordRecord.propsNeedCastKeys, emits = GenPagesRecordRecord.emits, components = GenPagesRecordRecord.components, styles = GenPagesRecordRecord.styles, setup = fun(props: ComponentPublicInstance): Any? {
        return GenPagesRecordRecord.setup(props as GenPagesRecordRecord)
    }
    )
}
, fun(instance, renderer): GenPagesRecordRecord {
    return GenPagesRecordRecord(instance, renderer)
}
)
val default__14: UTSJSONObject = object : UTSJSONObject() {
    var text = object : UTSJSONObject() {
        var type = ""
        var show = true
        var text = ""
        var prefixIcon = ""
        var suffixIcon = ""
        var mode = ""
        var href = ""
        var format = ""
        var call = false
        var openType = ""
        var bold = false
        var block = false
        var lines = ""
        var color = "#303133"
        var size = "15px"
        var iconStyle = object : UTSJSONObject() {
            var fontSize = "15px"
        }
        var decoration = "none"
        var margin = "0"
        var lineHeight = ""
        var align = "left"
        var wordWrap = "normal"
        var lang = "en"
        var sessionFrom = ""
        var sendMessageTitle = ""
        var sendMessagePath = ""
        var sendMessageImg = ""
        var showMessageCard = false
        var appParameter = ""
    }
}
var crtProp__7 = default__14["text"] as UTSJSONObject
val default__15: UTSJSONObject = object : UTSJSONObject() {
    var link = object : UTSJSONObject() {
        var color = `default`.getString("color.up-primary")
        var fontSize = "15px"
        var underLine = false
        var href = ""
        var mpTips = "链接已复制，请在浏览器打开"
        var lineColor = ""
        var text = ""
    }
}
var crtProp__8 = default__15["link"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpLinkUpLinkClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpLinkUpLink::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpLinkUpLink.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpLinkUpLink.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpLinkUpLink.inject, props = GenUniModulesUviewUltraComponentsUpLinkUpLink.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpLinkUpLink.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpLinkUpLink.emits, components = GenUniModulesUviewUltraComponentsUpLinkUpLink.components, styles = GenUniModulesUviewUltraComponentsUpLinkUpLink.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpLinkUpLink {
    return GenUniModulesUviewUltraComponentsUpLinkUpLink(instance)
}
)
val GenUniModulesUviewUltraComponentsUpTextUpTextClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpTextUpText::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpTextUpText.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpTextUpText.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpTextUpText.inject, props = GenUniModulesUviewUltraComponentsUpTextUpText.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpTextUpText.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpTextUpText.emits, components = GenUniModulesUviewUltraComponentsUpTextUpText.components, styles = GenUniModulesUviewUltraComponentsUpTextUpText.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpTextUpText {
    return GenUniModulesUviewUltraComponentsUpTextUpText(instance)
}
)
val default__16: UTSJSONObject = object : UTSJSONObject() {
    var avatar = object : UTSJSONObject() {
        var src = ""
        var shape = "circle"
        var size: Number = 40
        var mode = "scaleToFill"
        var text = ""
        var bgColor = "#c0c4cc"
        var color = "#ffffff"
        var fontSize: Number = 18
        var icon = ""
        var mpAvatar = false
        var randomBgColor = false
        var defaultUrl = ""
        var colorIndex = ""
        var name = ""
    }
}
val GenUniModulesUviewUltraComponentsUpAvatarUpAvatarClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpAvatarUpAvatar::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.inject, props = GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.emits, components = GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.components, styles = GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.styles, setup = fun(props: ComponentPublicInstance): Any? {
        return GenUniModulesUviewUltraComponentsUpAvatarUpAvatar.setup(props as GenUniModulesUviewUltraComponentsUpAvatarUpAvatar)
    }
    )
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpAvatarUpAvatar {
    return GenUniModulesUviewUltraComponentsUpAvatarUpAvatar(instance)
}
)
val default__17: UTSJSONObject = object : UTSJSONObject() {
    var `switch` = object : UTSJSONObject() {
        var value = false
        var modelValue = false
        var loading = false
        var disabled = false
        var size: Number = 25
        var activeColor = "#2979ff"
        var inactiveColor = "#ffffff"
        var activeValue = true
        var inactiveValue = false
        var asyncChange = false
        var space: Number = 0
        var iconSize: Number = 16
        var beforeChange = null
    }
}
var switchProp = default__17["switch"] as UTSJSONObject
val GenUniModulesUviewUltraComponentsUpSwitchUpSwitchClass = CreateVueComponent(GenUniModulesUviewUltraComponentsUpSwitchUpSwitch::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "component", name = GenUniModulesUviewUltraComponentsUpSwitchUpSwitch.name, inheritAttrs = GenUniModulesUviewUltraComponentsUpSwitchUpSwitch.inheritAttrs, inject = GenUniModulesUviewUltraComponentsUpSwitchUpSwitch.inject, props = GenUniModulesUviewUltraComponentsUpSwitchUpSwitch.props, propsNeedCastKeys = GenUniModulesUviewUltraComponentsUpSwitchUpSwitch.propsNeedCastKeys, emits = GenUniModulesUviewUltraComponentsUpSwitchUpSwitch.emits, components = GenUniModulesUviewUltraComponentsUpSwitchUpSwitch.components, styles = GenUniModulesUviewUltraComponentsUpSwitchUpSwitch.styles)
}
, fun(instance, renderer): GenUniModulesUviewUltraComponentsUpSwitchUpSwitch {
    return GenUniModulesUviewUltraComponentsUpSwitchUpSwitch(instance)
}
)
val GenPagesMineMineClass = CreateVueComponent(GenPagesMineMine::class.java, fun(): VueComponentOptions {
    return VueComponentOptions(type = "page", name = "", inheritAttrs = GenPagesMineMine.inheritAttrs, inject = GenPagesMineMine.inject, props = GenPagesMineMine.props, propsNeedCastKeys = GenPagesMineMine.propsNeedCastKeys, emits = GenPagesMineMine.emits, components = GenPagesMineMine.components, styles = GenPagesMineMine.styles, setup = fun(props: ComponentPublicInstance): Any? {
        return GenPagesMineMine.setup(props as GenPagesMineMine)
    }
    )
}
, fun(instance, renderer): GenPagesMineMine {
    return GenPagesMineMine(instance, renderer)
}
)
fun createApp(): UTSJSONObject {
    val app = createSSRApp(GenAppClass)
    app.use(default__1)
    return _uO("app" to app)
}
fun main(app: IApp) {
    definePageRoutes()
    defineAppConfig()
    (createApp()["app"] as VueApp).mount(app, GenUniApp())
}
open class UniAppConfig : io.dcloud.uniapp.appframe.AppConfig {
    override var name: String = "车辆监控"
    override var appid: String = "__UNI__BD0D0E1"
    override var versionName: String = "1.0.1"
    override var versionCode: String = "101"
    override var uniCompilerVersion: String = "4.87"
    constructor() : super() {}
}
fun definePageRoutes() {
    __uniRoutes.push(UniPageRoute(path = "pages/login/login", component = GenPagesLoginLoginClass, meta = UniPageMeta(isQuit = true), style = _uM("navigationBarTitleText" to "登录", "navigationBarHidden" to true)))
    __uniRoutes.push(UniPageRoute(path = "pages/index/index", component = GenPagesIndexIndexClass, meta = UniPageMeta(isQuit = false), style = _uM("navigationBarTitleText" to "首页")))
    __uniRoutes.push(UniPageRoute(path = "pages/record/record", component = GenPagesRecordRecordClass, meta = UniPageMeta(isQuit = false), style = _uM("navigationBarTitleText" to "工作记录")))
    __uniRoutes.push(UniPageRoute(path = "pages/mine/mine", component = GenPagesMineMineClass, meta = UniPageMeta(isQuit = false), style = _uM("navigationBarTitleText" to "个人中心")))
}
val __uniTabBar: Map<String, Any?>? = _uM("color" to "#999999", "selectedColor" to "#007AFF", "backgroundColor" to "#ffffff", "borderStyle" to "black", "list" to _uA(
    _uM("pagePath" to "pages/index/index", "text" to "首页", "iconPath" to "static/icon/home.png", "selectedIconPath" to "static/icon/home-active.png"),
    _uM("pagePath" to "pages/record/record", "text" to "工作记录", "iconPath" to "static/icon/record.png", "selectedIconPath" to "static/icon/record-active.png"),
    _uM("pagePath" to "pages/mine/mine", "text" to "我", "iconPath" to "static/icon/mine.png", "selectedIconPath" to "static/icon/mine-active.png")
))
val __uniLaunchPage: Map<String, Any?> = _uM("url" to "pages/login/login", "style" to _uM("navigationBarTitleText" to "登录", "navigationBarHidden" to true))
fun defineAppConfig() {
    __uniConfig.entryPagePath = "/pages/login/login"
    __uniConfig.globalStyle = _uM("navigationBarTextStyle" to "black", "navigationBarTitleText" to "应用名称", "navigationBarBackgroundColor" to "#F8F8F8", "backgroundColor" to "#F8F8F8")
    __uniConfig.getTabBarConfig = fun(): Map<String, Any>? {
        return _uM("color" to "#999999", "selectedColor" to "#007AFF", "backgroundColor" to "#ffffff", "borderStyle" to "black", "list" to _uA(
            _uM("pagePath" to "pages/index/index", "text" to "首页", "iconPath" to "static/icon/home.png", "selectedIconPath" to "static/icon/home-active.png"),
            _uM("pagePath" to "pages/record/record", "text" to "工作记录", "iconPath" to "static/icon/record.png", "selectedIconPath" to "static/icon/record-active.png"),
            _uM("pagePath" to "pages/mine/mine", "text" to "我", "iconPath" to "static/icon/mine.png", "selectedIconPath" to "static/icon/mine-active.png")
        ))
    }
    __uniConfig.tabBar = __uniConfig.getTabBarConfig()
    __uniConfig.conditionUrl = ""
    __uniConfig.uniIdRouter = _uM()
    __uniConfig.ready = true
}
var `___$up` = `$up`
var VueComponent.`$up`
    get() = `___$up`
    set(value) {
        `___$up` = value
    }
open class GenUniApp : UniAppImpl() {
    open val vm: GenApp?
        get() {
            return getAppVm() as GenApp?
        }
    open val `$vm`: GenApp?
        get() {
            return getAppVm() as GenApp?
        }
}
fun getApp(): GenUniApp {
    return getUniApp() as GenUniApp
}
