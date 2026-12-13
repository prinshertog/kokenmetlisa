package be.freedombox.backend.service;

import be.freedombox.backend.exception.FileException;
import be.freedombox.backend.exception.IllegalInputException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
public class FileService {
    private final Path fileLocation = Paths.get("Files").toAbsolutePath().normalize();

    /**
     * Zet een bestandsnaam om naar een pad binnen de Files-map.
     * Weigert alles wat uit die map kan ontsnappen (../, absolute paden, scheidingstekens).
     */
    Path resolveSafe(String fileName) {
        if (fileName == null || fileName.isBlank()
                || fileName.contains("/") || fileName.contains("\\") || fileName.contains("\0")
                || fileName.equals(".") || fileName.equals("..")) {
            throw new IllegalInputException("Invalid file name");
        }
        Path resolved = fileLocation.resolve(fileName).normalize();
        try {
            Files.createDirectories(fileLocation);
        } catch (IOException e) {
            throw new FileException("Files folder could not be created");
        }
        if (!resolved.getParent().equals(fileLocation)) {
            throw new IllegalInputException("Invalid file name");
        }
        return resolved;
    }
    public void saveFile(MultipartFile multipartFile, String fileName) {
        try {
            File directory = new File(fileLocation.toUri());
            if (!directory.exists()) {
                boolean created = directory.mkdirs();
                if (created) {
                    System.out.println("Files folder was created because it did not already exist.");
                } else {
                    System.out.println("Files folder was not created, something went wrong.");
                }
            }
            File file = resolveSafe(fileName).toFile();
            try (FileOutputStream fileOutputStream = new FileOutputStream(file)) {
                fileOutputStream.write(multipartFile.getBytes());
                System.out.println("File was created at " + fileLocation);
            } catch (Exception e) {
                System.out.println("File was not created" + e.getMessage());
            }

        } catch (Exception e) {
            throw new FileException(e.getMessage());
        }
    }

    public void saveImage(BufferedImage image, String imageName) throws FileException  {
        try {
            File outputFile = resolveSafe(imageName).toFile();
            ImageIO.write(image, "jpg", outputFile);
        } catch (IOException e) {
            throw new FileException(e.toString());
        }
    }

    public void deleteFile(String fileName) {
        if (fileName == null || fileName.isBlank()) return;
        File file;
        try {
            file = resolveSafe(fileName).toFile();
        } catch (IllegalInputException e) {
            System.out.println("Refusing to delete file with invalid name");
            return;
        }
        boolean success = file.delete();
        if (!success) System.out.println("File could not be deleted");
        else System.out.println("File was deleted at " + fileLocation);
    }

    public byte[] getFile(String fileName) throws IOException {
        Path file = resolveSafe(fileName);
        return Files.readAllBytes(file);
    }
}
