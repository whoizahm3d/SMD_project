package com.example.smd_project.utils;

import android.graphics.Canvas;
import android.graphics.RectF;

import com.github.mikephil.charting.animation.ChartAnimator;
import com.github.mikephil.charting.interfaces.dataprovider.BarDataProvider;
import com.github.mikephil.charting.interfaces.datasets.IBarDataSet;
import com.github.mikephil.charting.renderer.BarChartRenderer;
import com.github.mikephil.charting.utils.Transformer;
import com.github.mikephil.charting.utils.ViewPortHandler;

public class RoundedBarChartRenderer extends BarChartRenderer {

    private final float mRadius;

    public RoundedBarChartRenderer(BarDataProvider chart, ChartAnimator animator, ViewPortHandler viewPortHandler, float radius) {
        super(chart, animator, viewPortHandler);
        this.mRadius = radius;
    }

    @Override
    protected void drawDataSet(Canvas c, IBarDataSet dataSet, int index) {
        if (mBarBuffers == null || index >= mBarBuffers.length || mBarBuffers[index] == null) {
            initBuffers();
            if (mBarBuffers == null || index >= mBarBuffers.length || mBarBuffers[index] == null) {
                return;
            }
        }

        BarDataProvider trans = mChart;
        Transformer transObj = trans.getTransformer(dataSet.getAxisDependency());

        mBarBuffers[index].feed(dataSet);
        transObj.pointValuesToPixel(mBarBuffers[index].buffer);

        for (int j = 0, i = 0; j < mBarBuffers[index].size(); j += 4, i++) {
            if (!mViewPortHandler.isInBoundsLeft(mBarBuffers[index].buffer[j + 2]))
                continue;
            if (!mViewPortHandler.isInBoundsRight(mBarBuffers[index].buffer[j]))
                break;

            RectF rectF = new RectF(
                    mBarBuffers[index].buffer[j],
                    mBarBuffers[index].buffer[j + 1],
                    mBarBuffers[index].buffer[j + 2],
                    mBarBuffers[index].buffer[j + 3]
            );

            if (rectF.top > rectF.bottom) {
                float top = rectF.top;
                rectF.top = rectF.bottom;
                rectF.bottom = top;
            }

            mRenderPaint.setColor(dataSet.getColor(i));
            c.drawRoundRect(rectF, mRadius, mRadius, mRenderPaint);
        }
    }
}
