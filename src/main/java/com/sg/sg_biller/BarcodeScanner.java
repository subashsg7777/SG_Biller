package com.sg.sg_biller;

import com.github.sarxos.webcam.Webcam;
import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.common.GlobalHistogramBinarizer;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/**
 * Continuously scans frames from the webcam and notifies when a QR code is detected.
 */
public class BarcodeScanner implements Runnable {

    private final Webcam webcam;
    private final QRCodeListener listener;
    private volatile boolean running = true;
	private final MultiFormatReader reader;
	private final Map<DecodeHintType, Object> decodeHints;

    public interface QRCodeListener {
        void onQRCodeDetected(String text);
    }

	public BarcodeScanner(Webcam webcam, QRCodeListener listener) {
        this.webcam = webcam;
        this.listener = listener;

		// Configure ZXing to focus on QR codes and try harder
		this.decodeHints = new EnumMap<>(DecodeHintType.class);
		List<BarcodeFormat> formats = Arrays.asList(BarcodeFormat.QR_CODE);
		this.decodeHints.put(DecodeHintType.POSSIBLE_FORMATS, formats);
		this.decodeHints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
		this.decodeHints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
		// Some QR renderings are inverted (light on dark)
		this.decodeHints.put(DecodeHintType.ALSO_INVERTED, Boolean.TRUE);

		this.reader = new MultiFormatReader();
		this.reader.setHints(this.decodeHints);
    }

    @Override
    public void run() {
        if (!webcam.isOpen()) {
            webcam.open();
        }

        while (running) {
            try {
				BufferedImage image = webcam.getImage();
                if (image == null) {
                    continue;
                }

				// Try several decoding strategies to improve robustness
				String decoded = tryDecode(image);
				if (decoded != null && listener != null) {
					listener.onQRCodeDetected(decoded);
				}

                Thread.sleep(200); // scan every 200ms

            } catch (Exception e) {
                e.printStackTrace();
            }

        }
    }
	private String tryDecode(BufferedImage image) {
		// 1) Hybrid binarizer (default)
		String text = decodeOnce(image, false, false);
		if (text != null) return text;

		// 2) Global histogram binarizer
		text = decodeOnce(image, true, false);
		if (text != null) return text;

		// 3) Try rotations (90, 180, 270) with hybrid
		BufferedImage rotated = rotateImage(image, 90);
		text = decodeOnce(rotated, false, false);
		if (text != null) return text;

		rotated = rotateImage(image, 180);
		text = decodeOnce(rotated, false, false);
		if (text != null) return text;

		rotated = rotateImage(image, 270);
		text = decodeOnce(rotated, false, false);
		if (text != null) return text;

		// 4) Rotations with global histogram (last resort)
		rotated = rotateImage(image, 90);
		text = decodeOnce(rotated, true, false);
		if (text != null) return text;

		rotated = rotateImage(image, 180);
		text = decodeOnce(rotated, true, false);
		if (text != null) return text;

		rotated = rotateImage(image, 270);
		text = decodeOnce(rotated, true, false);
		return text;
	}

	private String decodeOnce(BufferedImage image, boolean useHistogram, boolean pureBarcode) {
		try {
			LuminanceSource source = new BufferedImageLuminanceSource(image);
			BinaryBitmap bitmap = new BinaryBitmap(useHistogram ? new GlobalHistogramBinarizer(source) : new HybridBinarizer(source));
			if (pureBarcode) {
				decodeHints.put(DecodeHintType.PURE_BARCODE, Boolean.TRUE);
			}
			Result result = reader.decodeWithState(bitmap);
			if (result != null) {
				return result.getText();
			}
		} catch (NotFoundException ignore) {
			// try next strategy
		} finally {
			reader.reset();
			decodeHints.remove(DecodeHintType.PURE_BARCODE);
		}
		return null;
	}

	private static BufferedImage rotateImage(BufferedImage src, double angleDegrees) {
		int w = src.getWidth();
		int h = src.getHeight();
		BufferedImage dst = new BufferedImage(w, h, src.getType());
		Graphics2D g2d = dst.createGraphics();
		AffineTransform transform = new AffineTransform();
		transform.rotate(Math.toRadians(angleDegrees), w / 2.0, h / 2.0);
		g2d.drawImage(src, transform, null);
		g2d.dispose();
		return dst;
	}

    public void stop() {
        running = false;
    }
}
