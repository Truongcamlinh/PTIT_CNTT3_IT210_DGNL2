package com.dgnl.ex01.controller;

import com.dgnl.ex01.model.Artwork;
import com.dgnl.ex01.model.Category;
import com.dgnl.ex01.service.ArtworkService;
import com.dgnl.ex01.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Controller
public class ArtworkController {
    private final ArtworkService artworkService;
    private final CategoryService categoryService;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Autowired
    public ArtworkController(ArtworkService artworkService,
                             CategoryService categoryService) {
        this.artworkService = artworkService;
        this.categoryService = categoryService;
    }

    @ModelAttribute("categories")
    public List<Category> categories() {
        return categoryService.findAll();
    }

    @GetMapping({"/", "/artworks"})
    public String list(@RequestParam(value = "page", defaultValue = "0") int page,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "categoryId", required = false) String categoryId,
                       Model model) {

        Pageable pageable = PageRequest.of(Math.max(0, page), 5);
        Long selectedCategoryId = parseCategoryId(categoryId);
        Page<Artwork> pageData = artworkService.search(keyword, selectedCategoryId, pageable);

        model.addAttribute("artworks", pageData.getContent());
        model.addAttribute("pageData", pageData);
        model.addAttribute("currentPage", pageData.getNumber());
        model.addAttribute("totalPages", pageData.getTotalPages());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("selectedCategoryId", categoryId == null ? "" : categoryId);

        return "artworks/list";
    }

    @GetMapping("/artworks/new")
    public String createForm(Model model) {
        if (!model.containsAttribute("artwork")) {
            Artwork artwork = new Artwork();
            artwork.setDate(LocalDate.now());
            model.addAttribute("artwork", artwork);
        }
        return "artworks/form";
    }

    @PostMapping("/artworks")
    public String create(@Valid @ModelAttribute("artwork") Artwork artwork,
                         BindingResult bindingResult,
                         @RequestParam(value = "coverImageFile", required = false) MultipartFile coverImageFile) throws IOException {

        if (bindingResult.hasErrors()) {
            return "artworks/form";
        }

        applyCategory(artwork);
        if (coverImageFile != null && !coverImageFile.isEmpty()) {
            artwork.setCoverImage(storeCoverImage(coverImageFile));
        }

        artworkService.save(artwork);
        return "redirect:/artworks";
    }

    @GetMapping("/artworks/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Artwork artwork = artworkService.findById(id).orElse(null);
        if (artwork == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Artwork not found");
            return "redirect:/artworks";
        }
        if (!model.containsAttribute("artwork")) {
            artwork.setCategoryId(artwork.getCategory() != null ? artwork.getCategory().getId() : null);
            model.addAttribute("artwork", artwork);
        }
        return "artworks/form";
    }

    @PostMapping("/artworks/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("artwork") Artwork artwork,
                         BindingResult bindingResult,
                         @RequestParam(value = "coverImageFile", required = false) MultipartFile coverImageFile) throws IOException {

        if (bindingResult.hasErrors()) {
            return "artworks/form";
        }

        artwork.setId(id);
        applyCategory(artwork);
        if (coverImageFile != null && !coverImageFile.isEmpty()) {
            artwork.setCoverImage(storeCoverImage(coverImageFile));
        }

        artworkService.save(artwork);
        return "redirect:/artworks";
    }

    @PostMapping("/artworks/{id}/delete")
    public String delete(@PathVariable Long id) {
        artworkService.deleteById(id);
        return "redirect:/artworks";
    }

    private void applyCategory(Artwork artwork) {
        if (artwork.getCategoryId() == null) {
            artwork.setCategory(null);
            return;
        }

        Category category = categoryService.findById(artwork.getCategoryId()).orElse(null);
        artwork.setCategory(category);
    }

    private Long parseCategoryId(String categoryId) {
        if (categoryId == null || categoryId.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(categoryId);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String storeCoverImage(MultipartFile file) throws IOException {
        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(uploadRoot);

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());
        String extension = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0) {
            extension = originalName.substring(dot);
        }

        String storedName = UUID.randomUUID() + extension;
        Path target = uploadRoot.resolve(storedName);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return storedName;
    }
}
