package com.caohieu.rookbooks.controller.admin;

import com.caohieu.rookbooks.controller.common.BaseController;
import com.caohieu.rookbooks.dto.BookSearchDTO;
import com.caohieu.rookbooks.entity.Book;
import com.caohieu.rookbooks.entity.Category;
import com.caohieu.rookbooks.service.BookService;
import com.caohieu.rookbooks.service.CategoryService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@AllArgsConstructor
@Controller
@RequestMapping("/admin/books_management")
public class AdminBookController extends BaseController {

    private final BookService bookService;
    private final CategoryService categoryService;


    @GetMapping
    public String showBooksPage(Model model,
                                @RequestParam(name = "page", defaultValue = "1") int page,
                                @RequestParam(name = "size", defaultValue = "4") int size,
                                @ModelAttribute("search") BookSearchDTO search) {
        Page<Book> bookPage = bookService.searchBooks(search, PageRequest.of(page - 1, size));
        List<Category> categories = categoryService.getAllCategories();

        model.addAttribute("bookPage", bookPage);
        model.addAttribute("categories", categories);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", bookPage.getTotalPages());

        return "admin/books";
    }


    @GetMapping("/add")
    public String showAddBookForm(Model model) {
        List<Category> categories = categoryService.getAllCategories();
        model.addAttribute("categories", categories);
        model.addAttribute("book", new Book());
        return "admin/books_add_or_update";
    }

    @PostMapping("/add")
    public String addOrUpdateBook(@ModelAttribute("book") @Valid Book book,
                                  BindingResult bindingResult,
                                  @RequestParam("cover_image") MultipartFile coverImage,
                                  Model model
            , RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            List<Category> categories = categoryService.getAllCategories();
            model.addAttribute("categories", categories);
            model.addAttribute("error", "Đã có lỗi xảy ra vui lòng nhập lại");
            return "admin/books_add_or_update";
        }


        if (book.getId() != null) {
            // Check if there is an existing book with the given ID
            Book existingBook = bookService.getBookById(book.getId());
            if (existingBook != null) {
                // Update the book with new data
                if (book.getPublishedDate() == null) {
                    book.setPublishedDate(existingBook.getPublishedDate());
                }
                if (coverImage.isEmpty()) {
                    book.setCoverImage(existingBook.getCoverImage());
                }
                try {
                    bookService.editBook(book, coverImage);
                    Book editedBook = bookService.getBookById(book.getId());
                    model.addAttribute("book", editedBook);
                    redirectAttributes.addFlashAttribute("message", "Sửa thông tin sách thành công!");
                } catch (IOException ex) {
                    List<Category> categories = categoryService.getAllCategories();
                    model.addAttribute("categories", categories);
                    model.addAttribute("error", "Không thể lưu ảnh bìa, vui lòng thử lại");
                    return "admin/books_add_or_update";
                }
            } else {
                List<Category> categories = categoryService.getAllCategories();
                model.addAttribute("categories", categories);
                model.addAttribute("error", "Không tìm thấy sách cần cập nhật");
                return "admin/books_add_or_update";
            }
        } else {
            Book exist = bookService.getBookByName(book.getTitle());

            if (exist != null) {
                List<Category> categories = categoryService.getAllCategories();
                model.addAttribute("categories", categories);
                model.addAttribute("error", "Đã tồn tại sách với tên này");
                return "admin/books_add_or_update";
            } else {
                try {
                    bookService.addBook(book, coverImage);
                } catch (IOException | IllegalArgumentException ex) {
                    List<Category> categories = categoryService.getAllCategories();
                    model.addAttribute("categories", categories);
                    model.addAttribute("error", ex.getMessage());
                    return "admin/books_add_or_update";
                }
            }
            redirectAttributes.addFlashAttribute("message", "Thêm sách thành công!");
        }

        return "redirect:/admin/books_management";
    }


    @GetMapping("/edit/{id}")
    public String showEditBookForm(@PathVariable Long id, Model model) {
        Book book = bookService.getBookById(id);
        List<Category> categories = categoryService.getAllCategories();
        model.addAttribute("book", book);
        model.addAttribute("categories", categories);

        return "admin/books_add_or_update";
    }


    @GetMapping("/delete/{id}")
    public String deleteBook(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean activeFlag, RedirectAttributes redirectAttributes) {
        try{
            bookService.setActiveFlag(id, activeFlag);
            // Add a success message to the model
            String action = activeFlag ? "kích hoạt lại trạng thái đang bán cho" : "cập nhật trạng thái không bán cho";
            redirectAttributes.addFlashAttribute("message", action + " sách thành công!");

            return "redirect:/admin/books_management";
        } catch (Exception ex){
            redirectAttributes.addFlashAttribute("message", ex.getMessage());
            return "redirect:/admin/books_management";
        }


    }


}
