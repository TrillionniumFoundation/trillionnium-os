package org.trillionnium.hepta.local;

import org.trillionnium.hepta.background.ContactsReadOnlyPlan;
import org.trillionnium.hepta.background.ProfileInstallation;

/** Denies only the known Contacts-to-Dialer mapping in the ordinary General
 * resource domain. Returning does not admit another target or grant authority.
 * A separate model-readonly domain must supply its own live lifecycle. */
final class GeneralAppContactsRouting {
    static final String CODE="CONTACTS_GENERAL_MODEL_ROUTE_UNAVAILABLE";
    private GeneralAppContactsRouting(){}
    static void requireOrdinaryTarget(ProfileInstallation target){
        if(ContactsReadOnlyPlan.applies(target))throw new Refusal();
    }
    static final class Refusal extends IllegalStateException {
        Refusal(){super(CODE+": 当前通讯录会转接到另一应用，通用模型任务暂不支持此只读入口；尚未创建应用后台空间。");}
    }
}
