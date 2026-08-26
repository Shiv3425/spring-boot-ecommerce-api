package com.shibu.Ecommerce.dto;

import java.math.BigDecimal;

public class CartItemResponse {

	
	private Long id;
	private Long productId;
	private String productName;
	private String imageUrl;
	private BigDecimal price;
	private Integer quantity;
	private BigDecimal subtotal;
	
	public CartItemResponse() {
		
	}

	public CartItemResponse(Long id, Long productId, String productName, String imageUrl, BigDecimal price, Integer quantity,
			BigDecimal subtotal) {
		super();
		this.id = id;
		this.productId = productId;
		this.productName = productName;
		this.imageUrl = imageUrl;
		this.price = price;
		this.quantity = quantity;
		this.subtotal = subtotal;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getProductId() {
		return productId;
	}

	public void setProductId(Long productId) {
		this.productId = productId;
	}

	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public BigDecimal getSubtotal() {
		return subtotal;
	}

	public void setSubtotal(BigDecimal subtotal) {
		this.subtotal = subtotal;
	}
	
}
