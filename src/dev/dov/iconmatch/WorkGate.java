package dev.dov.iconmatch;
/** Coalesces incoming requests without replacing a running Android job. */
public final class WorkGate {
 private boolean running,dirty;
 public synchronized boolean begin(){if(running){dirty=true;return false;}running=true;dirty=false;return true;}
 public synchronized boolean request(){if(!running)return false;dirty=true;return true;}
 public synchronized boolean again(){if(dirty){dirty=false;return true;}running=false;return false;}
 public synchronized boolean failed(){running=false;boolean follow=dirty;dirty=false;return follow;}
}
