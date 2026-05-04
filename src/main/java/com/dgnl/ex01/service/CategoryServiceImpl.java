package com.dgnl.ex01.service;

import com.dgnl.ex01.model.Artwork;
import com.dgnl.ex01.model.Category;
import com.dgnl.ex01.repository.ArtworkRepository;
import com.dgnl.ex01.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final ArtworkRepository artworkRepository;

    @Autowired
    public CategoryServiceImpl(CategoryRepository categoryRepository, ArtworkRepository artworkRepository) {
        this.categoryRepository = categoryRepository;
        this.artworkRepository = artworkRepository;
    }

    @Override
    public Page<Category> list(Pageable pageable) {
        return categoryRepository.findAll(pageable);
    }

    @Override
    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    @Override
    public Optional<Category> findById(Long id) {
        return categoryRepository.findById(id);
    }

    @Override
    public Category save(Category category) {
        return categoryRepository.save(category);
    }

    @Override
    public void deleteById(Long id) {
        Category category = categoryRepository.findById(id).orElse(null);
        if (category == null) {
            return;
        }

        List<Artwork> artworks = artworkRepository.findAllByCategory_Id(id);
        for (Artwork artwork : artworks) {
            artwork.setCategory(null);
        }
        artworkRepository.saveAll(artworks);
        categoryRepository.delete(category);
    }
}

