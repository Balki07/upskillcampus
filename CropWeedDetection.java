import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import javax.imageio.ImageIO;
import org.json.JSONArray;
import org.json.JSONObject;

public class RoboflowDetector extends JFrame {
    private JLabel imageLabel;

    // Replace with your Roboflow details
    private static final String API_KEY = "YOUR_API_KEY";
    private static final String PROJECT_NAME = "YOUR_PROJECT";
    private static final String MODEL_VERSION = "YOUR_MODEL_VERSION";

    public RoboflowDetector() {
        setTitle("Crop & Weed Detection");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton uploadButton = new JButton("Upload Image");
        uploadButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                chooseAndPredictImage();
            }
        });

        imageLabel = new JLabel("Upload an image to start", JLabel.CENTER);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(uploadButton, BorderLayout.NORTH);
        getContentPane().add(new JScrollPane(imageLabel), BorderLayout.CENTER);
    }

    private void chooseAndPredictImage() {
        JFileChooser fileChooser = new JFileChooser();
        int option = fileChooser.showOpenDialog(this);
        if (option == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                BufferedImage inputImage = ImageIO.read(file);
                BufferedImage outputImage = predictAndDraw(inputImage);

                imageLabel.setIcon(new ImageIcon(outputImage));
                imageLabel.setText("");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    private BufferedImage predictAndDraw(BufferedImage inputImage) throws Exception {
        // Convert image to byte array
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(inputImage, "jpg", baos);
        byte[] imageBytes = baos.toByteArray();

        // Send POST request
        String urlString = "https://detect.roboflow.com/" + PROJECT_NAME + "/" + MODEL_VERSION
                + "?api_key=" + API_KEY;
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setDoOutput(true);
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/octet-stream");

        OutputStream os = conn.getOutputStream();
        os.write(imageBytes);
        os.close();

        // Get response
        BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        String inputLine;
        StringBuilder response = new StringBuilder();
        while ((inputLine = in.readLine()) != null) {
            response.append(inputLine);
        }
        in.close();

        JSONObject jsonResponse = new JSONObject(response.toString());
        JSONArray predictions = jsonResponse.getJSONArray("predictions");

        // Draw bounding boxes
        BufferedImage outputImage = new BufferedImage(inputImage.getWidth(), inputImage.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = outputImage.createGraphics();
        g2d.drawImage(inputImage, 0, 0, null);
        g2d.setColor(Color.RED);
        g2d.setStroke(new BasicStroke(2));

        for (int i = 0; i < predictions.length(); i++) {
            JSONObject obj = predictions.getJSONObject(i);
            int x = obj.getInt("x");
            int y = obj.getInt("y");
            int w = obj.getInt("width");
            int h = obj.getInt("height");
            String cls = obj.getString("class");

            g2d.drawRect(x - w / 2, y - h / 2, w, h);
            g2d.drawString(cls, x - w / 2, y - h / 2 - 5);
        }

        g2d.dispose();
        return outputImage;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new RoboflowDetector().setVisible(true);
            }
        });
    }
}
