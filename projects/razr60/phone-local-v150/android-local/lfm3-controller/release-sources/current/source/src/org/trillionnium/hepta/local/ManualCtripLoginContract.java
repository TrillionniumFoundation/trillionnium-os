package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/** Human-only data binding. It is not accepted from model JSON, Intents or RPC. */
final class ManualCtripLoginContract {
    static final String PACKAGE="ctrip.android.view";
    static final String OWNER="本人手动登录携程工作资料的后台界面；不运行模型，关闭窗口后结束本次人工会话。";
    static final int MAX_TEXT=512;
    static final class Scope {
        final String task,generation,target,token;final int user,uid,display,window,androidTask,parentTask;final long serial;
        Scope(String task,String generation,String target,String pkg,int user,int uid,long serial,int display,
                int window,int androidTask,int parentTask,String token){
            need(task!=null&&task.matches("[0-9a-f]{32}")&&generation!=null&&!generation.isEmpty()
                    &&target!=null&&target.matches("[0-9a-f]{64}")&&PACKAGE.equals(pkg)
                    &&user==10&&uid/100000==user&&serial>=0&&display>1&&window>=0&&androidTask>0
                    &&parentTask>0&&parentTask!=androidTask
                    &&token!=null&&!token.isEmpty(),"MANUAL_LOGIN_SCOPE_REQUIRED");
            this.task=task;this.generation=generation;this.target=target;this.user=user;this.uid=uid;
            this.serial=serial;this.display=display;this.window=window;this.androidTask=androidTask;this.parentTask=parentTask;this.token=token;
        }
        void requireSame(Scope now){
            need(now!=null&&task.equals(now.task)&&generation.equals(now.generation)&&target.equals(now.target)
                    &&user==now.user&&uid==now.uid&&serial==now.serial&&display==now.display&&window==now.window
                    &&androidTask==now.androidTask&&parentTask==now.parentTask&&token.equals(now.token),"MANUAL_LOGIN_SCOPE_CHANGED");
        }
    }
    static final class Input implements AutoCloseable {
        final Scope scope;final String node,operation;final long deadline;
        private final AtomicBoolean consumed=new AtomicBoolean();
        private char[] text;
        Input(Scope scope,String node,String operation,char[] text,long now,long deadline){
            need(scope!=null&&node!=null&&!node.isEmpty()&&now>=0&&deadline>now&&deadline-now<=30000,
                    "MANUAL_LOGIN_INPUT_BINDING");
            need("click".equals(operation)||"type".equals(operation)||"scroll_forward".equals(operation)
                    ||"scroll_backward".equals(operation),"MANUAL_LOGIN_INPUT_KIND");
            need("type".equals(operation)?text!=null&&text.length<=MAX_TEXT:text==null,"MANUAL_LOGIN_INPUT_TEXT");
            this.scope=scope;this.node=node;this.operation=operation;this.deadline=deadline;
            this.text=text==null?null:text.clone();
        }
        synchronized char[] consume(Scope actual,String currentNode,long now,boolean visibleHumanUi){
            need(visibleHumanUi&&now>=0&&now<deadline&&Objects.equals(node,currentNode),"MANUAL_LOGIN_INPUT_STALE");
            scope.requireSame(actual);
            need(consumed.compareAndSet(false,true),"MANUAL_LOGIN_INPUT_ALREADY_CONSUMED");
            return text==null?null:text.clone();
        }
        boolean consumed(){return consumed.get();}
        public synchronized void close(){consumed.set(true);if(text!=null){Arrays.fill(text,'\0');text=null;}}
    }
    static boolean transactionLabel(String label){
        return label!=null&&label.matches("(?is).*(?:支付|付款|下单|提交订单|确认订单|购买|预订|预定|转账|充值|pay now|buy now|checkout|place order).*");
    }
    static void need(boolean ok,String code){if(!ok)throw new IllegalStateException(code);}
    private ManualCtripLoginContract(){}
}
