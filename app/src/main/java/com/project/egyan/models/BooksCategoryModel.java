package com.project.egyan.models;

import java.io.Serializable;
import java.util.ArrayList;

public class BooksCategoryModel implements Serializable {

    String categoryName;
    ArrayList<BooksModel> booksModels = new ArrayList<>();

    public void addBook(BooksModel model) {
        if (booksModels != null) {
            booksModels.add(model);
        }
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public ArrayList<BooksModel> getBooksModels() {
        return booksModels;
    }

    public void setBooksModels(ArrayList<BooksModel> booksModels) {
        this.booksModels = booksModels;
    }
}
