package com.example.notes_appcreator.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatImageView;

public class ArchArtworkView extends AppCompatImageView {

    private final Path archPath = new Path();
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerWhitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ArchArtworkView(Context context, AttributeSet attrs) {
        super(context, attrs);
        // обводка
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(Color.parseColor("#111111"));
        borderPaint.setStrokeWidth(20f);

        //  белая обводка
        innerWhitePaint.setStyle(Paint.Style.STROKE);
        innerWhitePaint.setColor(Color.WHITE);
        innerWhitePaint.setStrokeWidth(2f);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        archPath.reset();


// 1/12 от высоты самой рамки
        float archHeight = h / 12f;

        float pad = 4f; // отступ сверху


        archPath.moveTo(pad, h - pad);

        archPath.lineTo(pad, archHeight);

        archPath.quadTo(w / 2f, -archHeight, w - pad, archHeight);

        archPath.lineTo(w - pad, h - pad);

        archPath.close();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // Обрезаем картинку
        int saveCount = canvas.save();
        canvas.clipPath(archPath);


        super.onDraw(canvas);
        canvas.restoreToCount(saveCount);
 // рамка поверх края
        canvas.drawPath(archPath, borderPaint);


        canvas.drawPath(archPath, innerWhitePaint);
    }
}
