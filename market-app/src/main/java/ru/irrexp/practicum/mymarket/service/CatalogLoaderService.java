package ru.irrexp.practicum.mymarket.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.reactive.TransactionalOperator;
import ru.irrexp.practicum.mymarket.entity.Item;
import ru.irrexp.practicum.mymarket.repository.ItemRepository;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CatalogLoaderService {

    private final ItemRepository itemRepository;
    private final TransactionalOperator transactionalOperator;

    @Setter
    @Value("${mymarket.catalog.file}")
    private String catalogFilePath;

    private static final Set<String> ALLOWED_IMG_EXTENSIONS = Set.of("png", "jpg", "jpeg");

    @PostConstruct
    public void loadCatalog() {
        File catalogFile = new File(catalogFilePath);

        if (!catalogFile.exists() || !catalogFile.isFile()) {
            return;
        }

        List<Item> items = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(catalogFile), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                parseLine(line).ifPresent(items::add);
            }
        } catch (IOException e) {
            return;
        }

        if (items.isEmpty()) return;

        itemRepository.deleteAll()
                .thenMany(itemRepository.saveAll(items))
                .as(transactionalOperator::transactional)
                .then()
                .block();
    }

    private Optional<Item> parseLine(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }

        String content = line.trim();
        String[] parts = content.split(";", -1);
        if (parts.length != 4) {
            return Optional.empty();
        }

        String title = parts[0].trim();
        String description = parts[1].trim();
        String imgPath = normalizeImgPath(parts[2].trim());
        String priceRaw = parts[3].trim();

        if (title.isEmpty() || imgPath.isEmpty() || !isValidImgPath(imgPath) || priceRaw.isEmpty()) {
            return Optional.empty();
        }

        long price;
        try {
            price = Long.parseLong(priceRaw);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }

        if (price < 1) {
            return Optional.empty();
        }

        Item item = new Item();
        item.setTitle(title);
        item.setDescription(description);
        item.setImgPath(imgPath);
        item.setPrice(price);

        return Optional.of(item);
    }

    private String normalizeImgPath(String imgPath) {
        return imgPath.replaceFirst("^/+", "");
    }

    private boolean isValidImgPath(String imgPath) {
        URI uri;
        try {
            uri = new URI(imgPath);
        } catch (URISyntaxException e) {
            return false;
        }

        if (uri.isAbsolute()
                && !"http".equalsIgnoreCase(uri.getScheme())
                && !"https".equalsIgnoreCase(uri.getScheme())) {
            return false;
        }

        String path = uri.getPath();
        if (path == null || path.isBlank() || path.contains("..")) {
            return false;
        }

        String fileName = path.substring(path.lastIndexOf('/') + 1);
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex <= 0) {
            return false;
        }
        String extension = fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        return ALLOWED_IMG_EXTENSIONS.contains(extension);
    }

}
