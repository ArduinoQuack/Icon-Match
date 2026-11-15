import dev.dov.iconmatch.Failure;
import java.lang.reflect.InvocationTargetException;
public final class FailureCheck {
 public static void main(String[] args){
  SecurityException primary=new SecurityException("Unable to find app for caller");primary.initCause(new RuntimeException("Remote stack trace"));
  Throwable reflected=new InvocationTargetException(primary);
  if(Failure.principal(reflected)!=primary)throw new AssertionError("Lost primary security error");
  if(!Failure.message(reflected).startsWith("SecurityException: Unable to find app"))throw new AssertionError("Wrong summary");
  if(!Failure.detail(reflected).contains("Caused by: java.lang.RuntimeException: Remote stack trace"))throw new AssertionError("Lost diagnostic cause");
  System.out.println("PASS: primary service-binding error retained with complete details.");
 }
}
