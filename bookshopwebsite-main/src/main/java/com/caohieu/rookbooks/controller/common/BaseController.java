package com.caohieu.rookbooks.controller.common;

import com.caohieu.rookbooks.entity.Book;
import com.caohieu.rookbooks.entity.Category;
import com.caohieu.rookbooks.entity.User;
import com.caohieu.rookbooks.dto.CartDTO;
import com.caohieu.rookbooks.service.CartService;
import com.caohieu.rookbooks.service.CategoryService;
import com.caohieu.rookbooks.service.BookService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.beans.factory.annotation.Value;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public abstract class BaseController {

    @Value("${facebook.page.id:}")
    private String facebookPageId;

    @Autowired
    private CartService cartService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private BookService bookService;

    @ModelAttribute("cartItemCount")
    public int cartItemCount(HttpSession session) {
        CartDTO cart = cartService.getCart(session);
        return cart.getCartItems().size();
    }

    @ModelAttribute("currentUser")
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof User) {
            return (User) authentication.getPrincipal();
        }
        return null;
    }

    @ModelAttribute("showChatWidget")
    public boolean showChatWidget() {
        return getCurrentUser() == null;
    }

    @ModelAttribute("categories")
    public List<Category> getCategories() {
        return categoryService.getAllCategories();
    }

    @ModelAttribute("headerCart")
    public CartDTO getHeaderCart(HttpSession session) {
        return cartService.getCart(session);
    }

    @ModelAttribute("favoritesList")
    public Set<Book> getFavoritesList() {
        User currentUser = getCurrentUser();
        if (currentUser != null) {
            return bookService.getFavoriteBooksByUserId(currentUser.getId());
        }
        return Collections.emptySet();
    }

    @ModelAttribute("newestBookIds")
    public Set<Long> getNewestBookIds() {
        return bookService.getNewestBooks().stream().map(Book::getId).collect(Collectors.toSet());
    }

    @ModelAttribute("hotBookIds")
    public Set<Long> getHotBookIds() {
        return bookService.getTopSellingBooksCurrentMonth().stream().map(Book::getId).collect(Collectors.toSet());
    }

    @ModelAttribute("facebookPageId")
    public String getFacebookPageId() {
        return facebookPageId;
    }

}