import dev.dov.iconmatch.BatchPolicy;
public final class BatchPolicyCheck {
 public static void main(String[] args){
  for(String state:new String[]{"existing","applied","apply_error","root_needed","waiting_ai","waiting_network","retry","needs_review","daily_limit","removed"})if(!BatchPolicy.queue(state))throw new AssertionError("Bulk reapply skipped "+state);
  for(String state:new String[]{"locked","restored","generating","reviewing","applying","ready","queued"})if(BatchPolicy.queue(state))throw new AssertionError("Bulk reset explicit choice or active work: "+state);
  BatchPolicy.Counts c=new BatchPolicy.Counts();for(String state:new String[]{"applied","applied","queued","generating","apply_error","waiting_ai","locked","removed"})c.add(state);
  if(c.total!=8||c.applied!=2||c.pending!=2||c.attention!=2||c.skipped!=2||!c.running())throw new AssertionError("Wrong batch progress");
  BatchPolicy.Counts finished=new BatchPolicy.Counts();finished.add("applied");finished.add("apply_error");if(finished.running()||finished.attention!=1)throw new AssertionError("Failure reported as running/success");
  System.out.println("PASS: covered/applied apps requeue; explicit choices and active generation are preserved; progress distinguishes applied, pending, skipped and attention.");
 }
}
