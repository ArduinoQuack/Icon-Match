import dev.dov.iconmatch.RetryGate;
public final class RetryGateCheck {
 public static void main(String[] args){RetryGate gate=new RetryGate();int[] scheduled={0};Runnable schedule=()->scheduled[0]++;
  gate.started();gate.request(schedule);gate.request(schedule);if(scheduled[0]!=0)throw new AssertionError("Retry replaced active job");
  gate.started();gate.finished(schedule);if(scheduled[0]!=0)throw new AssertionError("Retry interrupted another worker");
  gate.finished(schedule);if(scheduled[0]!=1)throw new AssertionError("Deferred retry lost or duplicated");
  gate.request(schedule);if(scheduled[0]!=2)throw new AssertionError("Idle retry lost");
  gate.started();gate.request(schedule);gate.cancel();gate.finished(schedule);if(scheduled[0]!=2)throw new AssertionError("Cancelled retry scheduled");
  System.out.println("PASS: retries wait for active workers, coalesce, schedule while idle and respect cancellation.");
 }
}
