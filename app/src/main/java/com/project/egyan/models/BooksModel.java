package com.project.egyan.models;

import java.io.Serializable;

public class BooksModel implements Serializable {

    private String booksTitle;
    private String booksImage;
    private String bookCategory;
    private String bookType;

    public String getBookType() {
        return bookType;
    }

    public void setBookType(String bookType) {
        this.bookType = bookType;
    }

    public String getBookCategory() {
        return bookCategory;
    }

    public void setBookCategory(String bookCategory) {
        this.bookCategory = bookCategory;
    }

    public String getBooksTitle() {
        return booksTitle;
    }

    public void setBooksTitle(String booksTitle) {
        this.booksTitle = booksTitle;
    }

    public String getBooksImage() {
        return booksImage;
    }

    public void setBooksImage(String booksImage) {
        this.booksImage = booksImage;
    }
}
