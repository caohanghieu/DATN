package com.caohieu.rookbooks.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "books")
public class Book extends AbstractBase {


    @NotBlank(message = "Tiêu đề không được để trống")
    @Size(max = 255, message = "Tiêu đề không được vượt quá 255 ký tự")
    @Column(name = "title")
    private String title;

    @NotBlank(message = "Tác giả không được để trống")
    @Size(max = 255, message = "Tên tác giả không được vượt quá 255 ký tự")
    @Column(name = "author")
    private String author;

    @NotBlank(message = "Nhà xuất bản không được để trống")
    @Size(max = 255, message = "Tên nhà xuất bản không được vượt quá 255 ký tự")
    @Column(name = "publisher")
    private String publisher;

    @Column(name = "published_date")
    private Date publishedDate;

    @NotNull(message = "Vui lòng chọn danh mục")
    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @NotNull(message = "Giá gốc không được để trống")
    @DecimalMin(value = "0.0", inclusive = false, message = "Giá gốc phải lớn hơn 0")
    @Column(name = "original_price")
    private Double originalPrice;

    @NotNull(message = "Giá sale không được để trống")
    @DecimalMin(value = "0.0", inclusive = false, message = "Giá sale phải lớn hơn 0")
    @Column(name = "sale_price")
    private Double salePrice;

    @NotNull(message = "Số lượng tồn kho không được để trống")
    @Min(value = 0, message = "Số lượng tồn kho không được âm")
    private Integer qty;

    @NotNull(message = "Số trang không được để trống")
    @Min(value = 1, message = "Số trang phải lớn hơn 0")
    @Column(name = "number_of_pages")
    private Integer numberOfPages;

    @NotBlank(message = "Mô tả không được để trống")
    @Lob
    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "cover_image")
    private String coverImage;

    @Column(name = "buy_count")
    private Integer buyCount;

    @Column(name = "total_revenue")
    private Double totalRevenue;


    @JsonIgnore
    @ManyToMany(mappedBy = "favoriteBooks", fetch = FetchType.EAGER)
    private Set<User> usersWhoFavorited;

    @JsonIgnore
    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<OrderDetail> orderDetails = new HashSet<>();

    public void addUser(User user) {
        Set<User> users = this.getUsersWhoFavorited();
        if (usersWhoFavorited == null) {
            usersWhoFavorited = new HashSet<>();
        }
        usersWhoFavorited.add(user);
        this.setUsersWhoFavorited(users);
    }

    public void removeUserWhoFavorited(User user) {
        if (this.usersWhoFavorited != null) {
            this.usersWhoFavorited.remove(user);
        }
    }

    public void addOrderDetail(OrderDetail orderDetail) {
        orderDetail.setBook(this);
        orderDetails.add(orderDetail);
    }

    @AssertTrue(message = "Giá sale không được lớn hơn giá gốc")
    public boolean isSalePriceValid() {
        if (salePrice == null || originalPrice == null) {
            return true;
        }
        return salePrice <= originalPrice;
    }

    @AssertTrue(message = "Ngày xuất bản không được ở tương lai")
    public boolean isPublishedDateValid() {
        if (publishedDate == null) {
            return true;
        }
        return !publishedDate.after(new Date());
    }
}