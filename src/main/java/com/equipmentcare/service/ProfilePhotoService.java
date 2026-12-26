package com.equipmentcare.service;

import com.equipmentcare.database.Database;
import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Secure profile photo validation, normalization, local storage, and cleanup service.
 */
public class ProfilePhotoService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    public static final int TARGET_AVATAR_SIZE = 256;

    private final UserDAO userDAO;

    /** Creates the service with the standard user data access object. */
    public ProfilePhotoService() {
        this(new UserDAO());
    }

    /**
     * Creates the service with an injected user data access object.
     *
     * @param userDAO data access object used to read and update profile photo paths
     */
    public ProfilePhotoService(final UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Resolves the directory used to store normalized profile photos.
     *
     * @return the normalized profile photo storage directory
     */
    public static Path getPhotoStorageDirectory() {
        Path dbParent = Database.getDatabasePath().toAbsolutePath().getParent();
        Path base = dbParent != null ? dbParent : Path.of(System.getProperty("user.home"), ".equipmentcare");
        return base.resolve("profile-photos").normalize();
    }

    /**
     * Resolves a stored photo identifier strictly within the profile-photos directory,
     * rejecting path traversal or absolute paths.
     *
     * @param storedIdentifier stored file name to resolve
     * @return the resolved file path, or {@code null} for a blank or unsafe identifier
     */
    public static Path resolveStoredPhotoPath(final String storedIdentifier) {
        if (storedIdentifier == null || storedIdentifier.isBlank()) {
            return null;
        }
        String clean = storedIdentifier.trim();
        if (clean.contains("/") || clean.contains("\\") || clean.contains("..") || clean.indexOf('\0') >= 0) {
            return null;
        }
        Path storageDir = getPhotoStorageDirectory().toAbsolutePath().normalize();
        Path resolved = storageDir.resolve(clean).normalize();
        if (!resolved.startsWith(storageDir)) {
            return null;
        }
        return resolved;
    }

    /**
     * Validates that a source file exists, is within size limits, has PNG or JPEG magic bytes,
     * and decodes cleanly into a valid image.
     *
     * @param sourceFile image file to validate
     * @return the decoded image
     * @throws IllegalArgumentException if the file is missing, empty, too large, or not a valid PNG/JPEG image
     * @throws IOException if the file cannot be read
     */
    public BufferedImage validateAndLoadImage(final Path sourceFile) throws IOException {
        if (sourceFile == null || !Files.isRegularFile(sourceFile)) {
            throw new IllegalArgumentException("Selected photo file does not exist.");
        }
        long size = Files.size(sourceFile);
        if (size <= 0) {
            throw new IllegalArgumentException("Selected photo file is empty.");
        }
        if (size > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Profile photo must be 5 MB or smaller.");
        }

        if (!hasValidPngOrJpegHeader(sourceFile)) {
            throw new IllegalArgumentException("Unsupported image format. Please choose a valid PNG or JPEG image.");
        }

        BufferedImage loaded;
        try (InputStream in = Files.newInputStream(sourceFile)) {
            loaded = ImageIO.read(in);
        }
        if (loaded == null || loaded.getWidth() <= 0 || loaded.getHeight() <= 0) {
            throw new IllegalArgumentException("The selected file could not be decoded as a valid PNG or JPEG image.");
        }
        return loaded;
    }

    /**
     * Validates, normalizes, and saves a profile photo for the current user or an administrator's target user.
     *
     * @param targetUserId account identifier whose profile photo will be replaced
     * @param sourceFile selected PNG or JPEG image
     * @return the generated file name stored for the user's profile
     * @throws IllegalArgumentException if the account or image is invalid
     * @throws IOException if image data cannot be read or stored
     * @throws SQLException if account or profile-photo persistence fails
     * @throws SecurityException if the current user cannot modify the target account
     */
    public String saveUserProfilePhoto(final int targetUserId, final Path sourceFile)
            throws SQLException, IOException {
        User current = AccessControlService.requireAuthenticated();
        if (current.getId() != targetUserId && current.getRole() != Role.ADMIN) {
            throw new SecurityException("Access denied: you cannot modify another user's profile photo.");
        }
        return storePhotoForUser(targetUserId, sourceFile);
    }

    /**
     * Package/service-level helper used during student account registration right after user creation.
     */
    String savePhotoForNewUser(final int newUserId, final Path sourceFile) throws SQLException, IOException {
        return storePhotoForUser(newUserId, sourceFile);
    }

    /**
     * Removes a user's profile photo reference and deletes the file when no account still uses it.
     *
     * @param targetUserId account identifier whose photo will be removed
     * @throws IllegalArgumentException if the target account does not exist
     * @throws SQLException if account lookup or profile-photo persistence fails
     * @throws SecurityException if the current user cannot modify the target account
     */
    public void removeUserProfilePhoto(final int targetUserId) throws SQLException {
        User current = AccessControlService.requireAuthenticated();
        if (current.getId() != targetUserId && current.getRole() != Role.ADMIN) {
            throw new SecurityException("Access denied: you cannot remove another user's profile photo.");
        }
        User target = userDAO.findById(targetUserId);
        if (target == null) {
            throw new IllegalArgumentException("User account no longer exists.");
        }
        String oldPath = target.getProfilePhotoPath();
        userDAO.updateProfilePhoto(targetUserId, "");
        deletePhotoFileIfUnreferenced(oldPath, targetUserId);
        if (current.getId() == targetUserId) {
            AuthService.refreshCurrentUser();
        }
    }

    private String storePhotoForUser(final int userId, final Path sourceFile) throws SQLException, IOException {
        User target = userDAO.findById(userId);
        if (target == null) {
            throw new IllegalArgumentException("User account no longer exists.");
        }

        BufferedImage decoded = validateAndLoadImage(sourceFile);
        BufferedImage normalized = normalizeSquareAvatar(decoded, TARGET_AVATAR_SIZE);

        Path storageDir = getPhotoStorageDirectory();
        Files.createDirectories(storageDir);

        String safeFileName = "user_" + userId + "_" + UUID.randomUUID().toString().replace("-", "") + ".png";
        Path destination = storageDir.resolve(safeFileName).normalize();
        if (!destination.startsWith(storageDir.toAbsolutePath().normalize())) {
            throw new SecurityException("Invalid destination path.");
        }

        ImageIO.write(normalized, "png", destination.toFile());

        String oldPhoto = target.getProfilePhotoPath();
        userDAO.updateProfilePhoto(userId, safeFileName);
        deletePhotoFileIfUnreferenced(oldPhoto, userId);

        User current = AuthService.getCurrentUser();
        if (current != null && current.getId() == userId) {
            AuthService.refreshCurrentUser();
        }
        return safeFileName;
    }

    private void deletePhotoFileIfUnreferenced(final String oldFileName, final int excludeUserId) throws SQLException {
        Path resolved = resolveStoredPhotoPath(oldFileName);
        if (resolved == null) {
            return;
        }
        if (userDAO.countUsersWithPhotoPath(oldFileName, excludeUserId) == 0) {
            try {
                Files.deleteIfExists(resolved);
            } catch (IOException ignored) {
                // Non-fatal cleanup failure
            }
        }
    }

    private BufferedImage normalizeSquareAvatar(final BufferedImage source, final int size) {
        int srcW = source.getWidth();
        int srcH = source.getHeight();
        int cropSize = Math.min(srcW, srcH);
        int cropX = (srcW - cropSize) / 2;
        int cropY = (srcH - cropSize) / 2;

        BufferedImage cropped = source.getSubimage(cropX, cropY, cropSize, cropSize);
        BufferedImage output = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = output.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(cropped, 0, 0, size, size, null);
        } finally {
            g.dispose();
        }
        return output;
    }

    private boolean hasValidPngOrJpegHeader(final Path file) throws IOException {
        byte[] header = new byte[8];
        try (InputStream in = Files.newInputStream(file)) {
            int read = in.read(header);
            if (read < 3) {
                return false;
            }
            // PNG signature: 89 50 4E 47 0D 0A 1A 0A
            boolean isPng = read >= 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 0x50
                    && header[2] == 0x4E
                    && header[3] == 0x47
                    && header[4] == 0x0D
                    && header[5] == 0x0A
                    && header[6] == 0x1A
                    && header[7] == 0x0A;

            // JPEG SOI signature: FF D8 FF
            boolean isJpeg = (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;

            return isPng || isJpeg;
        }
    }
}
