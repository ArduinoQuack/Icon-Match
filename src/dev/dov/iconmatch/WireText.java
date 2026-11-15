package dev.dov.iconmatch;
/** Bound WebView messages; complete diagnostics remain available through Copy details. */
public final class WireText {
 public static String limit(String text,int max){if(text==null)return "";if(text.length()<=max)return text;int end=max;if(end>0&&Character.isHighSurrogate(text.charAt(end-1)))end--;return text.substring(0,end)+"…";}
 public static String summary(String text){if(text==null||text.isEmpty())return "";int newline=text.indexOf('\n');return limit(newline<0?text:text.substring(0,newline),240);}
}
