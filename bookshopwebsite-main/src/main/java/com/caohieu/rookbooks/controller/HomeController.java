package com.caohieu.rookbooks.controller;

import com.caohieu.rookbooks.controller.common.BaseController;
import com.caohieu.rookbooks.entity.Book;
import com.caohieu.rookbooks.entity.User;
import com.caohieu.rookbooks.service.BookService;
import com.caohieu.rookbooks.service.CategoryService;
import com.caohieu.rookbooks.service.RecommendationService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;


@AllArgsConstructor
@Controller

public class HomeController extends BaseController {

    private BookService bookService;
    private CategoryService categoryService;
    private RecommendationService recommendationService;

    @GetMapping("/")
    String getUserHomePage(Model model) {

        List<Book> top4BestSeller = bookService.getTop4BestSeller();
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("top4BestSeller", top4BestSeller);
        List<Book> newProducts = bookService.findAllTop16OrderByCreatedDate();
        model.addAttribute("newProducts", newProducts);

        // Newest books (top 8 by createdAt)
        List<Book> newestBooks = bookService.getNewestBooks();
        model.addAttribute("newestBooks", newestBooks);

        // Hot books (top selling this month)
        List<Book> hotBooks = bookService.getTopSellingBooksCurrentMonth();
        model.addAttribute("hotBooks", hotBooks);

        User currentUser = super.getCurrentUser();
        if (currentUser != null) {
            List<Book> recommendations = recommendationService.getRecommendationsForUser(currentUser.getId(), 8);
            model.addAttribute("recommendedBooks", recommendations);
        }

        return "user/index";
    }


}
