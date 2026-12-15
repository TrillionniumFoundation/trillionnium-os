package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Source-pinned Motorola Calculator 601500 role adapter; Project license MIT.
 * Evidence: installed APK SHA 82b3399d...3541e1e8, aapt2 resources,
 * display_std/sci/multi, activity_calculator_std, pad_numeric_std and item_history.
 * Static layouts establish roles only. Every result still requires complete,
 * fresh, owned runtime AX and accepted in-task input; no actual run is asserted.
 */
final class MotorolaCalculatorFacts {
    static final String BASE_APK="82b3399dcc5aa3c6c54f8eac65221a61a1aadb9420031bf2cd90a7523541e1e8";
    static final String SIGNER="c463fa2a0351086dd6328d9daf6218146ee1651521c1cb6b4c538f85eeec7a3c";
    static final String PREFIX="com.motorola.cn.calculator:id/";
    static final GeneralAppCalculatorResult.DisplayProfile PROFILE=create();
    private MotorolaCalculatorFacts(){}
    private static GeneralAppCalculatorResult.DisplayProfile create(){
        Map<String,String> keys=new LinkedHashMap<String,String>();
        for(int i=0;i<=9;i++)keys.put(PREFIX+"digit_"+i,Integer.toString(i));
        keys.put(PREFIX+"digit_point",".");
        keys.put(PREFIX+"op_add","+");keys.put(PREFIX+"op_sub","-");
        keys.put(PREFIX+"op_mul","*");keys.put(PREFIX+"op_div","/");
        keys.put(PREFIX+"clr","clear");keys.put(PREFIX+"eq","=");
        keys.put(PREFIX+"op_positive_negative","negate");keys.put(PREFIX+"del","backspace");
        // Parentheses/scientific keys are not inferred from unreviewed layouts.
        return new GeneralAppCalculatorResult.DisplayProfile(
                "com.motorola.cn.calculator/com.motorola.cn.calculator.Calculator",
                601500L,BASE_APK,SIGNER,PREFIX+"display_layout",PREFIX+"formula",
                PREFIX+"formula_or_result",PREFIX+"pad_layout",keys,
                Arrays.asList(PREFIX+"history_recycle_view",PREFIX+"history_edit_recycle_view",
                        PREFIX+"item_formula",PREFIX+"item_result"));
    }
}
