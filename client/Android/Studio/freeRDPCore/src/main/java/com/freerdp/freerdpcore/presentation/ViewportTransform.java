/*
   Viewport and session-coordinate transform helper

   Copyright 2026 FreeRDP Contributors

   This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0.
   If a copy of the MPL was not distributed with this file, You can obtain one at
   http://mozilla.org/MPL/2.0/.
*/

package com.freerdp.freerdpcore.presentation;

/**
 * Single source of truth for converting between remote session pixel coordinates and Android
 * view coordinates when scaling a session picture to fit the viewport and applying user zoom.
 * Kept free of Android framework dependencies so it can be unit-tested on the JVM.
 */
public final class ViewportTransform
{
	public static final float SCALE_EPSILON = 0.0001f;

	private int contentWidth = 0;
	private int contentHeight = 0;
	private int viewportWidth = 0;
	private int viewportHeight = 0;
	private int viewWidth = 0;
	private int viewHeight = 0;
	private int paddingWidth = 0;
	private int paddingHeight = 0;
	private float userZoom = 1.0f;
	private float fitScale = 1.0f;
	private boolean scaleToFit = true;
	private boolean railMode = false;

	public boolean setContentSize(int width, int height)
	{
		contentWidth = Math.max(0, width);
		contentHeight = Math.max(0, height);
		return recomputeFitScale();
	}

	public boolean setViewportSize(int width, int height)
	{
		if ((width <= 0) || (height <= 0))
			return false;
		if ((viewportWidth == width) && (viewportHeight == height))
			return false;
		viewportWidth = width;
		viewportHeight = height;
		return recomputeFitScale();
	}

	public void setViewSize(int width, int height)
	{
		viewWidth = Math.max(0, width);
		viewHeight = Math.max(0, height);
	}

	public boolean setPadding(int width, int height)
	{
		if ((paddingWidth == width) && (paddingHeight == height))
			return false;
		paddingWidth = width;
		paddingHeight = height;
		return recomputeFitScale();
	}

	public int getPaddingWidth()
	{
		return paddingWidth;
	}

	public int getPaddingHeight()
	{
		return paddingHeight;
	}

	public void setUserZoom(float zoom)
	{
		userZoom = zoom;
	}

	public float getUserZoom()
	{
		return userZoom;
	}

	public boolean setScaleToFit(boolean enabled)
	{
		if (scaleToFit == enabled)
			return false;
		scaleToFit = enabled;
		return recomputeFitScale();
	}

	public boolean isScaleToFit()
	{
		return scaleToFit;
	}

	public boolean setRailMode(boolean rail)
	{
		if (railMode == rail)
			return false;
		railMode = rail;
		return recomputeFitScale();
	}

	public boolean isRailMode()
	{
		return railMode;
	}

	public boolean hasViewport()
	{
		return (viewportWidth > 0) && (viewportHeight > 0);
	}

	public float getFitScale()
	{
		return fitScale;
	}

	public float getEffectiveScale()
	{
		if (railMode)
			return userZoom;
		return userZoom * fitScale;
	}

	public int measureWidth()
	{
		int measured = (int)(contentWidth * getEffectiveScale()) + paddingWidth;
		if (scaleToFit && !railMode && (viewportWidth > 0) && (viewportHeight > 0))
			measured = Math.max(measured, viewportWidth);
		return measured;
	}

	public int measureHeight()
	{
		int measured = (int)(contentHeight * getEffectiveScale()) + paddingHeight;
		if (scaleToFit && !railMode && (viewportWidth > 0) && (viewportHeight > 0))
			measured = Math.max(measured, viewportHeight);
		return measured;
	}

	public float getOffsetX()
	{
		final int containerWidth = (viewWidth > 0) ? viewWidth : measureWidth();
		return computeOffset(contentWidth * getEffectiveScale(), containerWidth - paddingWidth);
	}

	public float getOffsetY()
	{
		final int containerHeight = (viewHeight > 0) ? viewHeight : measureHeight();
		return computeOffset(contentHeight * getEffectiveScale(), containerHeight - paddingHeight);
	}

	public float getExpectedOffsetX()
	{
		return computeOffset(contentWidth * getEffectiveScale(), measureWidth() - paddingWidth);
	}

	public float getExpectedOffsetY()
	{
		return computeOffset(contentHeight * getEffectiveScale(), measureHeight() - paddingHeight);
	}

	public float viewToContentX(float viewX)
	{
		final float scale = getEffectiveScale();
		if (scale <= 0.0f)
			return 0.0f;
		return (viewX - getOffsetX()) / scale;
	}

	public float viewToContentY(float viewY)
	{
		final float scale = getEffectiveScale();
		if (scale <= 0.0f)
			return 0.0f;
		return (viewY - getOffsetY()) / scale;
	}

	public int clampContentX(int x)
	{
		if (contentWidth <= 0)
			return 0;
		if (x < 0)
			return 0;
		if (x >= contentWidth)
			return contentWidth - 1;
		return x;
	}

	public int clampContentY(int y)
	{
		if (contentHeight <= 0)
			return 0;
		if (y < 0)
			return 0;
		if (y >= contentHeight)
			return contentHeight - 1;
		return y;
	}

	/**
	 * Computes the scroll delta needed to keep the content point under {@code focus} stationary
	 * when transitioning from {@code (oldScale, oldOffset)} to {@code (newScale, newOffset)}.
	 */
	public static int computeZoomScrollDelta(float oldScroll, float focus, float oldScale,
	                                         float oldOffset, float newScale, float newOffset)
	{
		if (oldScale <= 0.0f)
			return 0;
		final float contentPos = (oldScroll + focus - oldOffset) / oldScale;
		final float newScroll = contentPos * newScale + newOffset - focus;
		return Math.round(newScroll - oldScroll);
	}

	private static float computeOffset(float drawn, float available)
	{
		if (drawn >= available)
			return 0.0f;
		return (available - drawn) / 2.0f;
	}

	private boolean recomputeFitScale()
	{
		float fit = 1.0f;
		if (scaleToFit && !railMode && (contentWidth > 0) && (contentHeight > 0) &&
		    (viewportWidth > 0) && (viewportHeight > 0))
		{
			final int availableWidth = viewportWidth - paddingWidth;
			final int availableHeight = viewportHeight - paddingHeight;
			if ((availableWidth > 0) && (availableHeight > 0))
			{
				final float scaleX = (float)availableWidth / (float)contentWidth;
				final float scaleY = (float)availableHeight / (float)contentHeight;
				fit = Math.min(scaleX, scaleY);
			}
		}

		final boolean changed = Math.abs(fit - fitScale) > SCALE_EPSILON;
		fitScale = fit;
		return changed;
	}
}
