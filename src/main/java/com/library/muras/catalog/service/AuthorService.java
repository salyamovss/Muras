package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.PublicAuthorResponse;
import org.springframework.data.domain.Page;

import java.util.List;

public interface AuthorService {

    // авторы опубликованных материалов на языке сайта, по алфавиту
    Page<PublicAuthorResponse> getPublicAuthors(String lang, String search, String letter, int page, int size);

    // первые буквы имён для фильтра по алфавиту
    List<String> getLetters(String lang);
}
