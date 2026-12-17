package com.sirena.stickers;
import android.os.SystemClock;
import java.util.Locale;

final class PerfTime {
    static String seconds(long began){return String.format(Locale.getDefault(),"%.1f s",(SystemClock.elapsedRealtime()-began)/1000.0);}
}
