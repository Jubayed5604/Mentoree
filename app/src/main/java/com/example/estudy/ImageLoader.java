package com.example.estudy;

import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

public class ImageLoader {

    // Function to load and resize image using Glide
    public void loadImageIntoImageView(String imageUrl, ImageView imageView, int width, int height, int placeholderResId) {
        // Use Glide to load and resize the image
        Glide.with(imageView.getContext())
                .load(imageUrl)  // URL of the image
                .apply(new RequestOptions().override(width, height))  // Resize to specified width and height
                .placeholder(placeholderResId)  // Set placeholder image while loading
                .error(placeholderResId)  // Set error image if image load fails
                .into(imageView);  // Set the loaded image into ImageView
    }
}
