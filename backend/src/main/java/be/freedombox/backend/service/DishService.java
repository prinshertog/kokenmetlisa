package be.freedombox.backend.service;

import be.freedombox.backend.domain.Category;
import be.freedombox.backend.domain.Dish;
import be.freedombox.backend.dto.DishDTO;
import be.freedombox.backend.exception.CategoryException;
import be.freedombox.backend.exception.DishException;
import be.freedombox.backend.exception.FileException;
import be.freedombox.backend.exception.ObjectDoesNotExistException;
import be.freedombox.backend.repository.CategoryRepository;
import be.freedombox.backend.repository.DishRepository;
import be.freedombox.backend.request.DishRequest;
import be.freedombox.backend.request.DishUpdateRequest;
import be.freedombox.backend.tools.Mapper;
import be.freedombox.backend.tools.Validator;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class DishService {
    private final DishRepository dishRepository;
    private final CategoryRepository categoryRepository;
    private final FileService fileService;

    @Autowired
    public DishService(DishRepository dishRepository, CategoryRepository categoryRepository, FileService fileService) {
        this.dishRepository = dishRepository;
        this.categoryRepository = categoryRepository;
        this.fileService = fileService;
    }

    public void create(DishRequest dishRequest, MultipartFile file) {
        try {
            if (file.getContentType() == null || !file.getContentType().startsWith("image/")) {
                throw new IllegalArgumentException("Uploaded file is not an image");
            }
            // De server kiest de bestandsnaam: een naam uit de request wordt nooit als pad gebruikt.
            String imageName = generateImageName(file);
            BufferedImage image = convertToBufferedImage(file);
            BufferedImage resizedImage = resizeImage(image, 600, 600);
            fileService.saveImage(resizedImage, imageName);
            fileService.saveFile(file, "full-" + imageName);
            Dish dish = Mapper.toDish(dishRequest);
            dish.setImageName(imageName);
            dishRepository.save(dish);
        } catch (Exception e) {
            throw new DishException("Failed to create dish: " + e.getMessage());
        }
    }

    public List<DishDTO> getById(Long id) {
        return dishRepository.findById(id)
                .stream()
                .map(Mapper::toDishDTO)
                .toList();
    }

    public void delete(Long id) {
        if (dishRepository.findById(id).isEmpty())
            throw new ObjectDoesNotExistException("The dish with id " + id + " does not exist");
        fileService.deleteFile(dishRepository
                .findById(id)
                .get()
                .getImageName()
        );
        fileService.deleteFile("full-" + dishRepository.findById(id).get().getImageName());
        dishRepository.deleteById(id);
    }

    public void update(DishUpdateRequest dishUpdateRequest, MultipartFile file) {
        if (dishRepository.findById(dishUpdateRequest.getId()).isEmpty())
            throw new ObjectDoesNotExistException("Dish does not exist so cannot be updated.");

        Dish dish = dishRepository.findById(dishUpdateRequest.getId()).get();

        if (!dishUpdateRequest.getDishName().isEmpty())
            dish.setName(dishUpdateRequest.getDishName());

        if (!dishUpdateRequest.getDescription().isEmpty())
            dish.setDescription(dishUpdateRequest.getDescription());

        List<Category> categories = dishUpdateRequest
                .getCategories()
                .stream()
                .map(Mapper::toCategory)
                .toList();
        dish.setCategories(new ArrayList<>(categories));

        if (file != null) {
            if (file.getContentType() == null || !file.getContentType().startsWith("image/")) {
                throw new IllegalArgumentException("Uploaded file is not an image");
            }
            String oldImageName = dish.getImageName();
            String imageName = generateImageName(file);
            BufferedImage image = convertToBufferedImage(file);
            BufferedImage resizedImage = resizeImage(image, 600, 600);
            fileService.saveImage(resizedImage, imageName);
            fileService.saveFile(file, "full-" + imageName);
            dish.setImageName(imageName);
            fileService.deleteFile(oldImageName);
            if (oldImageName != null) fileService.deleteFile("full-" + oldImageName);
        }

        dishRepository.save(dish);
    }

    public List<DishDTO> getByCategory(String category) {
        Category categoryObject = categoryRepository.findByName(
                Validator.initCap(category)
        ).orElseThrow(() -> new CategoryException("Wrong category name, category could not be found."));

        return dishRepository.findByCategories(categoryObject)
                .stream()
                .map(Mapper::toDishDTO)
                .toList().reversed();
    }

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    /** Unieke, veilige bestandsnaam: tijdstempel + UUID + toegelaten extensie. */
    static String generateImageName(MultipartFile file) {
        String extension = "jpg";
        String original = file.getOriginalFilename();
        if (original != null) {
            int dot = original.lastIndexOf('.');
            if (dot >= 0 && dot < original.length() - 1) {
                String candidate = original.substring(dot + 1).toLowerCase(Locale.ROOT);
                if (ALLOWED_EXTENSIONS.contains(candidate)) extension = candidate;
            }
        }
        return System.currentTimeMillis() + "-" + UUID.randomUUID() + "." + extension;
    }

    private BufferedImage resizeImage(BufferedImage originalImage, int targetWidth, int targetHeight) throws FileException {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            Thumbnails.of(originalImage)
                    .size(targetWidth, targetHeight)
                    .outputFormat("JPEG")
                    .outputQuality(0.50)
                    .toOutputStream(outputStream);
            byte[] data = outputStream.toByteArray();
            ByteArrayInputStream inputStream = new ByteArrayInputStream(data);
            return ImageIO.read(inputStream);
        } catch (IOException e) {
            throw new FileException(e.toString());
        }
    }

    private BufferedImage convertToBufferedImage(MultipartFile file) throws FileException {
        try (InputStream inputStream = file.getInputStream()) {
            return ImageIO.read(inputStream);
        } catch (IOException e) {
            throw new FileException(e.toString());
        }
    }

    public Page<DishDTO> getDishesForPage(int pageNumber) {
        Pageable pageable = PageRequest.of(pageNumber, 24, Sort.by(Sort.Direction.DESC, "id"));
        Page<Dish> dishes = dishRepository.findAll(pageable);
        return dishes.map(Mapper::toDishDTO);
    }

    public Page<DishDTO> getDishesForPage(int pageNumber, String categoryName) {
        Pageable pageable = PageRequest.of(pageNumber, 24, Sort.by(Sort.Direction.DESC, "id"));
        Page<Dish> dishes = dishRepository.findByCategories(getByName(categoryName), pageable);
        return dishes.map(Mapper::toDishDTO);
    }

    private Category getByName(String categoryName) {
        return categoryRepository.findByName(categoryName)
                .orElseThrow(() -> new CategoryException("Invalid category name, category not found"));
    }
}
