package com.udacity.catpoint.imageservice.service;
import java.awt.image.BufferedImage;

public interface ImageInterface
{
 boolean imageContainsCat(BufferedImage image,float Threshhold);
}

