import dev.dov.iconmatch.WorkGate;
public final class WorkGateCheck {
 static void check(boolean value){if(!value)throw new AssertionError("Work request lost or overlapped");}
 public static void main(String[] args){
  WorkGate gate=new WorkGate();check(!gate.request());check(gate.begin());check(gate.request());check(gate.request());check(gate.again());check(!gate.again());check(!gate.request());
  check(gate.begin());check(!gate.begin());check(gate.again());check(!gate.again());
  check(gate.begin());check(gate.request());check(gate.failed());check(gate.begin());check(!gate.again());
  System.out.println("PASS: mid-job requests trigger another pass, duplicate requests coalesce, overlapping starts are blocked, idle requests schedule and failures preserve pending work.");
 }
}
