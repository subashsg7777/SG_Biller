package com.sg.sg_biller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamPanel;
import com.github.sarxos.webcam.WebcamResolution;
import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.MapperFeature;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class QrReaderApp extends JFrame {

    private final JLabel statusLabel;
    private DetectedTextWindow textWindow;
    private volatile String lastDetectedText = null;
    private final Webcam webcam;
    private final WebcamPanel webcamPanel;
    private volatile boolean scanning;

    public QrReaderApp() {
        super("QR Reader");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        this.webcam = Webcam.getDefault();
        if (webcam == null) {
            throw new IllegalStateException("No webcam detected");
        }
        webcam.setViewSize(WebcamResolution.VGA.getSize());

        this.webcamPanel = new WebcamPanel(webcam);
        webcamPanel.setFPSDisplayed(true);
        webcamPanel.setFillArea(true);
        webcamPanel.setMirrored(true);

        this.statusLabel = new JLabel("Show a QR code to the camera...", SwingConstants.CENTER);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 14f));

        setLayout(new BorderLayout());
        add(webcamPanel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        setPreferredSize(new java.awt.Dimension(980, 640));
        pack();
        setLocationRelativeTo(null);

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                openTextWindow();
                startScanning();
            }

            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                stopScanning();
                closeTextWindow();
            }
        });
    }

    private void openTextWindow() {
        if (textWindow == null) {
            textWindow = new DetectedTextWindow();
        }
        textWindow.setVisible(true);
    }

    private void closeTextWindow() {
        if (textWindow != null) {
            textWindow.dispose();
            textWindow = null;
        }
    }

    private void startScanning() {
        if (scanning) return;
        scanning = true;
        if (!webcam.isOpen()) webcam.open();

        Thread worker = new Thread(this::scanLoop, "qr-scan-loop");
        worker.setDaemon(true);
        worker.start();
    }

    private void stopScanning() {
        scanning = false;
        try { Thread.sleep(50); } catch (InterruptedException ignored) {}
        if (webcam.isOpen()) webcam.close();
    }

    private void scanLoop() {
        final MultiFormatReader reader = new MultiFormatReader();
        final Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        try { hints.put(DecodeHintType.valueOf("ALSO_INVERTED"), Boolean.TRUE); } catch (IllegalArgumentException ignored) {}
        reader.setHints(hints);

        while (scanning) {
            try {
                BufferedImage image = webcam.getImage();
                if (image != null) {
                    String text = tryDecode(reader, image);
                    if (text != null) {
                        // Skip duplicates while the same QR is in view
                        if (text.equals(lastDetectedText)) {
                            Thread.sleep(150); // small backoff
                            continue;
                        }
                        lastDetectedText = text;
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("Detected: " + text);
                            ObjectMapper mapper = new ObjectMapper()
                                    .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true);
                            try {
                                Product pd = mapper.readValue(text, Product.class);
                                System.out.println("Detected : "+pd.getName());
                                if (textWindow != null) {
                                    textWindow.setText(text);
                                    textWindow.setProduct(pd);
                                }
                            } catch (JsonProcessingException ex) {
                                Logger.getLogger(QrReaderApp.class.getName()).log(Level.SEVERE, null, ex);
                                if (textWindow != null) {
                                    textWindow.setText(text);
                                }
                            }
                        });
                    }
                }
                Thread.sleep(150);
            } catch (Throwable t) {
                SwingUtilities.invokeLater(() -> statusLabel.setText("Error: " + t.getMessage()));
            }
        }
    }

    private String tryDecode(MultiFormatReader reader, BufferedImage image) {
        String v;
        if ((v = decode(reader, image, false, false)) != null) return v;
        if ((v = decode(reader, image, true, false)) != null) return v;
        if ((v = decode(reader, rotate(image, 90), false, false)) != null) return v;
        if ((v = decode(reader, rotate(image, 180), false, false)) != null) return v;
        if ((v = decode(reader, rotate(image, 270), false, false)) != null) return v;
        if ((v = decode(reader, rotate(image, 90), true, false)) != null) return v;
        if ((v = decode(reader, rotate(image, 180), true, false)) != null) return v;
        if ((v = decode(reader, rotate(image, 270), true, false)) != null) return v;
        return null;
    }

    private String decode(MultiFormatReader reader, BufferedImage img, boolean histogram, boolean pure) {
        try {
            LuminanceSource src = new BufferedImageLuminanceSource(img);
            BinaryBitmap bmp = new BinaryBitmap(histogram ? new GlobalHistogramBinarizer(src) : new HybridBinarizer(src));
            if (pure) reader.setHints(Collections.singletonMap(DecodeHintType.PURE_BARCODE, Boolean.TRUE));
            Result res = reader.decodeWithState(bmp);
            if (res != null) return res.getText();
        } catch (NotFoundException ignored) {
        } finally {
            reader.reset();
        }
        return null;
    }

    private static BufferedImage rotate(BufferedImage src, double deg) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = new BufferedImage(w, h, src.getType());
        Graphics2D g2 = dst.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.rotate(Math.toRadians(deg), w / 2.0, h / 2.0);
        g2.drawImage(src, 0, 0, null);
        g2.dispose();
        return dst;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new QrReaderApp().setVisible(true));
    }
}