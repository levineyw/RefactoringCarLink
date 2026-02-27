package com.bicv.carlink.drawable;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class RoundedDrawable extends Drawable {
    private static final int BORDER_COLOR = 0x33000000;
    private static final int PARKING_COLOR = 0xAA0066FF;
    private static final String PARKING_STRING = "P";
    private final RoundedBitmapDrawable mRoundedBitmapDrawable;
    private final float mCornerRadius;
    private final Paint mBGPaint;
    private final Paint mPaint;
    private final Paint mParkingPaint;
    private RectF mDstRectF;
    private RectF mOldDstRectF = new RectF();
    private Path mParkingPath = new Path();
    private Rect mParkingRect = new Rect();
    private Paint.FontMetrics mParkingFontMetrics;
    private boolean mShowParking = false;

    public RoundedDrawable(Resources resources, Bitmap bitmap, float cornerRadius, float textSize) {
        mCornerRadius = cornerRadius;
        mRoundedBitmapDrawable = RoundedBitmapDrawableFactory.create(resources, bitmap);
        mRoundedBitmapDrawable.setCornerRadius(cornerRadius);
        mBGPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBGPaint.setColor(Color.WHITE);
        mBGPaint.setStyle(Paint.Style.FILL);
        mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(1);
        mPaint.setColor(BORDER_COLOR);
        mParkingPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        mParkingPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        mParkingPaint.setColor(Color.WHITE);
        mParkingPaint.setFakeBoldText(true);
        mParkingPaint.setTextAlign(Paint.Align.CENTER);
        mParkingPaint.setTextSize(textSize);
        mParkingPaint.setStrokeWidth(1);
        mParkingFontMetrics = mParkingPaint.getFontMetrics();
        try {
            Field field = RoundedBitmapDrawable.class.getDeclaredField("mDstRectF");
            field.setAccessible(true);
            mDstRectF = (RectF) field.get(mRoundedBitmapDrawable);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            e.printStackTrace();
        }
    }

    public void setShowParking(boolean showParking) {
        mShowParking = showParking;
    }

    @Override
    public void invalidateSelf() {
        super.invalidateSelf();
        mRoundedBitmapDrawable.invalidateSelf();
    }

    @Override
    public void setFilterBitmap(boolean filter) {
        mRoundedBitmapDrawable.setFilterBitmap(filter);
    }

    @Override
    public void setDither(boolean dither) {
        mRoundedBitmapDrawable.setDither(dither);
    }

    @Override
    public void setBounds(int left, int top, int right, int bottom) {
        mRoundedBitmapDrawable.setBounds(left, top, right, bottom);
        super.setBounds(left, top, right, bottom);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (mDstRectF != null) {
            mBGPaint.setColor(Color.WHITE);
            canvas.drawRoundRect(mDstRectF, mCornerRadius, mCornerRadius, mBGPaint);
        }
        mRoundedBitmapDrawable.draw(canvas);
        if (mDstRectF != null) {
            canvas.drawRoundRect(mDstRectF, mCornerRadius, mCornerRadius, mPaint);
        }
        if (mShowParking && mDstRectF != null) {
            if (!mOldDstRectF.equals(mDstRectF)) {
                mOldDstRectF.set(mDstRectF);
                mParkingPaint.getTextBounds(PARKING_STRING, 0, PARKING_STRING.length(), mParkingRect);
                RectF rectF = new RectF(mDstRectF.right - mCornerRadius * 2, mDstRectF.bottom - mCornerRadius * 2, mDstRectF.right, mDstRectF.bottom);
                mParkingPath.reset();
                mParkingPath.addArc(rectF, 0, 90);
                mParkingPath.lineTo(mDstRectF.right - (mParkingRect.height() + mParkingFontMetrics.descent) * 2, mDstRectF.bottom);
                mParkingPath.lineTo(mDstRectF.right, mDstRectF.bottom - (mParkingRect.height() + mParkingFontMetrics.descent) * 2);
                mParkingPath.lineTo(mDstRectF.right, mDstRectF.bottom - mCornerRadius * 2);
                mParkingPath.close();
            }
            mBGPaint.setColor(PARKING_COLOR);
            canvas.drawPath(mParkingPath, mBGPaint);
            canvas.drawText(PARKING_STRING, mDstRectF.right - mParkingRect.width(),
                    mDstRectF.bottom - mParkingFontMetrics.descent, mParkingPaint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        mRoundedBitmapDrawable.setAlpha(alpha);
    }

    @Override
    public int getAlpha() {
        return mRoundedBitmapDrawable.getAlpha();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        mRoundedBitmapDrawable.setColorFilter(colorFilter);
    }

    @Nullable
    @Override
    public ColorFilter getColorFilter() {
        return mRoundedBitmapDrawable.getColorFilter();
    }

    @Override
    public int getOpacity() {
        return mRoundedBitmapDrawable.getOpacity();
    }

    @Override
    public int getIntrinsicWidth() {
        return mRoundedBitmapDrawable.getIntrinsicWidth();
    }

    @Override
    public int getMinimumWidth() {
        return mRoundedBitmapDrawable.getMinimumWidth();
    }

    @Override
    public int getIntrinsicHeight() {
        return mRoundedBitmapDrawable.getIntrinsicHeight();
    }

    @Override
    public int getMinimumHeight() {
        return mRoundedBitmapDrawable.getMinimumHeight();
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        try {
            Method method = RoundedBitmapDrawable.class.getDeclaredMethod("onBoundsChange", Rect.class);
            method.setAccessible(true);
            method.invoke(mRoundedBitmapDrawable, bounds);
        } catch (NoSuchMethodException e) {
            e.printStackTrace();
        } catch (InvocationTargetException e) {
            e.printStackTrace();
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        }
    }
}
