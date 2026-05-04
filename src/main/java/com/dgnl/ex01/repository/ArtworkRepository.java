package com.dgnl.ex01.repository;

import com.dgnl.ex01.model.Artwork;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ArtworkRepository extends JpaRepository<Artwork, Long> {
    @Query("""
            select a
            from Artwork a
            left join a.category c
            where (:keyword is null or :keyword = '' or lower(a.title) like lower(concat('%', :keyword, '%')))
              and (:categoryId is null or c.id = :categoryId)
            """)
    Page<Artwork> search(@Param("keyword") String keyword,
                          @Param("categoryId") Long categoryId,
                          Pageable pageable);

    List<Artwork> findAllByCategory_Id(Long categoryId);
}

