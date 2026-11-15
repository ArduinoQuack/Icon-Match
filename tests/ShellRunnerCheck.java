import dev.dov.iconmatch.ShellRunner;
public final class ShellRunnerCheck {
 public static void main(String[] args)throws Exception{
  ShellRunner.Result root=ShellRunner.run(new String[]{"sh","-c","printf '0\\n'"},2000);if(root.code!=0||!root.text.trim().equals("0"))throw new AssertionError("UID probe output lost");
  String frame=ShellRunner.result("VM warning\nICONMATCH_RESULT={\"ok\":false,\"stage\":\"framework-bootstrap\"}\r\n");if(frame==null||!frame.contains("framework-bootstrap"))throw new AssertionError("Helper error was discarded");
  String literal="a'b\n$(printf unsafe)";ShellRunner.Result quote=ShellRunner.run(new String[]{"sh","-c","printf %s "+ShellRunner.quote(literal)},2000);if(!literal.equals(quote.text))throw new AssertionError("Unsafe shell quoting");
  ShellRunner.Result failed=ShellRunner.run(new String[]{"sh","-c","printf 'helper failed' >&2; exit 7"},2000);if(failed.code!=7||!failed.text.contains("helper failed"))throw new AssertionError("Helper failure hidden");
  ShellRunner.Result timeout=ShellRunner.run(new String[]{"sh","-c","sleep 1"},25);if(!timeout.timeout)throw new AssertionError("Timeout not enforced");
  System.out.println("PASS: UID output, structured bootstrap errors, literal argument quoting, native stderr/exit status, and bounded timeout.");
 }
}
