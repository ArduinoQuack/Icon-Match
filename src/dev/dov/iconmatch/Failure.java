package dev.dov.iconmatch;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.ExecutionException;
public final class Failure {
 public static Throwable principal(Throwable error){while((error instanceof InvocationTargetException||error instanceof ExecutionException)&&error.getCause()!=null)error=error.getCause();return error;}
 public static String message(Throwable error){Throwable p=principal(error);return p.getClass().getSimpleName()+": "+String.valueOf(p.getMessage());}
 public static String detail(Throwable error){java.io.StringWriter text=new java.io.StringWriter();principal(error).printStackTrace(new java.io.PrintWriter(text));return text.toString();}
}
