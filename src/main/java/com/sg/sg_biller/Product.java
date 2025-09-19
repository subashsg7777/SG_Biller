package com.sg.sg_biller;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Product {
    private Integer id;
    private String Name;
    private String Price;
    private String Category;
    private String Description;
    
    // Default constructor for Jackson
    public Product() {}
    
    // Getters and setters
    public Integer getId() {
        return id;
    }
    
    public void setId(Integer id) {
        this.id = id;
    }
    
    public String getName() {
        return Name;
    }
    
    public void setName(String name) {
        this.Name = name;
    }
    
    public String getPrice() {
        return Price;
    }
    
    public void setPrice(String price) {
        this.Price = price;
    }
    
    public String getCategory() {
        return Category;
    }
    
    public void setCategory(String category) {
        this.Category = category;
    }
    
    public String getDescription() {
        return Description;
    }
    
    public void setDescription(String description) {
        this.Description = description;
    }
    
    @Override
    public String toString() {
        return "Product{" +
                "id=" + id +
                ", Name='" + Name + '\'' +
                ", Price='" + Price + '\'' +
                ", Category='" + Category + '\'' +
                ", Description='" + Description + '\'' +
                '}';
    }
}