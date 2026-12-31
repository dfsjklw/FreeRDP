/*
   Unit tests for ViewportTransform

   Copyright 2026 FreeRDP Contributors

   This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0.
   If a copy of the MPL was not distributed with this file, You can obtain one at
   http://mozilla.org/MPL/2.0/.
*/

package com.freerdp.freerdpcore.presentation;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ViewportTransformTest
{
	private static final float EPS = 0.001f;

	@Test public void fitsAndCentersLandscapeTablet()
	{
		ViewportTransform vt = new ViewportTransform();
		vt.setContentSize(1024, 768);
		vt.setViewportSize(2560, 1600);
		vt.setViewSize(2560, 1600);

		final float expectedScale = 1600.0f / 768.0f;
		final float expectedOffsetX = (2560.0f - 1024.0f * expectedScale) / 2.0f;

		assertTrue(vt.hasViewport());
		assertEquals(expectedScale, vt.getFitScale(), EPS);
		assertEquals(expectedScale, vt.getEffectiveScale(), EPS);
		assertEquals(expectedOffsetX, vt.getOffsetX(), EPS);
		assertEquals(0.0f, vt.getOffsetY(), EPS);
		assertEquals(2560, vt.measureWidth());
		assertEquals(1600, vt.measureHeight());
	}

	@Test public void scaleToFitDisabledUsesNativePixels()
	{
		ViewportTransform vt = new ViewportTransform();
		vt.setContentSize(1024, 768);
		vt.setViewportSize(2560, 1600);
		vt.setScaleToFit(false);
		vt.setViewSize(1024, 768);

		assertEquals(1.0f, vt.getFitScale(), EPS);
		assertEquals(1.0f, vt.getEffectiveScale(), EPS);
		assertEquals(0.0f, vt.getOffsetX(), EPS);
		assertEquals(0.0f, vt.getOffsetY(), EPS);
		assertEquals(1024, vt.measureWidth());
		assertEquals(768, vt.measureHeight());
	}

	@Test public void railModeIgnoresFitScale()
	{
		ViewportTransform vt = new ViewportTransform();
		vt.setContentSize(1024, 768);
		vt.setViewportSize(2560, 1600);
		vt.setUserZoom(1.5f);
		assertTrue(vt.setRailMode(true));

		assertEquals(1.5f, vt.getEffectiveScale(), EPS);
	}

	@Test public void paddingUpdatesFitScaleWithoutTopLeftShift()
	{
		ViewportTransform vt = new ViewportTransform();
		vt.setContentSize(1024, 768);
		vt.setViewportSize(2560, 1600);

		final float baseScale = vt.getFitScale();
		assertTrue(vt.setPadding(200, 100));
		assertTrue(vt.getFitScale() < baseScale);
		assertEquals(1500.0f / 768.0f, vt.getFitScale(), EPS);

		vt.setViewSize(vt.measureWidth(), vt.measureHeight());
		final float drawnW = 1024.0f * vt.getEffectiveScale();
		final float availableW = vt.measureWidth() - 200.0f;
		assertEquals((availableW - drawnW) / 2.0f, vt.getOffsetX(), EPS);
		assertEquals(0.0f, vt.getOffsetY(), EPS);
	}

	@Test public void viewToContentRoundTripAndClamp()
	{
		ViewportTransform vt = new ViewportTransform();
		vt.setContentSize(1024, 768);
		vt.setViewportSize(2560, 1600);
		vt.setViewSize(2560, 1600);

		final float scale = vt.getEffectiveScale();
		final float offX = vt.getOffsetX();
		assertEquals(512.0f, vt.viewToContentX(offX + 512.0f * scale), EPS);
		assertEquals(384.0f, vt.viewToContentY(384.0f * scale), EPS);

		assertEquals(0, vt.clampContentX(-10));
		assertEquals(1023, vt.clampContentX(1024));
		assertEquals(0, vt.clampContentY(-1));
		assertEquals(767, vt.clampContentY(9999));

		vt.setContentSize(0, 0);
		assertEquals(0, vt.clampContentX(50));
		assertEquals(0, vt.clampContentY(50));
	}

	@Test public void zoomScrollDeltaPinsFocusPoint()
	{
		// Case 1: transitioning from letterboxed (oldOffset > 0) to filling viewport (newOffset =
		// 0)
		final float oldScroll = 0.0f;
		final float focus = 1280.0f;
		final float oldScale = 1.0f;
		final float oldOffset = 200.0f;
		final float newScale = 2.0f;
		final float newOffset = 0.0f;

		final int delta = ViewportTransform.computeZoomScrollDelta(oldScroll, focus, oldScale,
		                                                           oldOffset, newScale, newOffset);
		final float oldContent = (oldScroll + focus - oldOffset) / oldScale;
		final float newContent = (oldScroll + delta + focus - newOffset) / newScale;
		assertEquals(oldContent, newContent, 1.0f);

		// Case 2: already filling viewport (oldOffset = 0, newOffset = 0)
		final int delta2 =
		    ViewportTransform.computeZoomScrollDelta(100.0f, 400.0f, 1.5f, 0.0f, 2.0f, 0.0f);
		final float oldContent2 = (100.0f + 400.0f) / 1.5f;
		final float newContent2 = (100.0f + delta2 + 400.0f) / 2.0f;
		assertEquals(oldContent2, newContent2, 1.0f);

		assertFalse(new ViewportTransform().hasViewport());
	}
}
