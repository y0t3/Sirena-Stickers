package com.sirena.stickers;

import android.graphics.Bitmap;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.SegmentationMask;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentationResult;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.concurrent.TimeUnit;

/** One detector per selected clip. Consume its frames in source-time order, never from the UI thread. */
final class MotionCutout implements AutoCloseable {
    enum Mode { NONE, PERSON, SUBJECT }
    private final Segmenter person;
    private final SubjectSegmenter subject;

    MotionCutout(Mode mode) {
        person=mode==Mode.PERSON?Segmentation.getClient(new SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE).build()):null;
        subject=mode==Mode.SUBJECT?SubjectSegmentation.getClient(new SubjectSegmenterOptions.Builder()
                .enableForegroundConfidenceMask().build()):null;
        if(person==null&&subject==null)throw new IllegalArgumentException("Modo de recorte no válido");
    }

    Bitmap cut(Bitmap source) throws Exception {
        if(Thread.currentThread().isInterrupted())throw new InterruptedException();
        final int w=source.getWidth(),h=source.getHeight(),count=w*h;
        final InputImage input=InputImage.fromBitmap(source,0);
        final float[] confidence=new float[count];
        try {
            if(person!=null) {
                // The default (non-raw) mask matches the source dimensions. STREAM_MODE
                // keeps the detector's temporal state as the person moves.
                SegmentationMask result=Tasks.await(person.process(input),45,TimeUnit.SECONDS);
                if(result.getWidth()!=w||result.getHeight()!=h)throw new IOException("Tamaño de máscara inesperado");
                ByteBuffer mask=result.getBuffer().duplicate().order(ByteOrder.nativeOrder());
                mask.rewind();
                if(mask.remaining()!=count*Float.BYTES)throw new IOException("Máscara incompleta");
                mask.asFloatBuffer().get(confidence);
            } else {
                // General subjects are experimental: this detector identifies foreground
                // independently in each frame; it does not lock onto a chosen identity.
                SubjectSegmentationResult result=Tasks.await(subject.process(input),45,TimeUnit.SECONDS);
                FloatBuffer mask=result.getForegroundConfidenceMask();
                if(mask==null)throw new IOException("Modelo de objetos aún no disponible");
                mask=mask.duplicate();mask.rewind();
                if(mask.remaining()!=count)throw new IOException("Máscara de objeto incompleta");
                mask.get(confidence);
            }
        } catch(InterruptedException ex) {
            Thread.currentThread().interrupt();throw ex;
        } catch(Exception ex) {
            throw new IOException(person!=null
                ?"No se pudo separar a la persona. Probá un tramo más corto y bien iluminado."
                :"No se pudo separar el objeto. Verificá Google Play Services y volvé a intentar (el modelo puede estar descargándose).",ex);
        }
        int[] pixels=new int[count];
        source.getPixels(pixels,0,w,0,0,w,h);
        CutoutAlpha.apply(pixels,confidence);
        return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
    }

    @Override public void close() {
        if(person!=null)person.close();
        if(subject!=null)subject.close();
    }
}
