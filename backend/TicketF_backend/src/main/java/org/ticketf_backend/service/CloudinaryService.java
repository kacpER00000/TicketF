package org.ticketf_backend.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.SignatureAlgorithm;
import com.cloudinary.utils.ObjectUtils;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.CloudinaryDTO;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
@AllArgsConstructor
public class CloudinaryService {
    private final Cloudinary cloudinary;
    public CloudinaryDTO apiSignRequest(){
        Map<String, Object> paramsToSign = new HashMap<>();
        Long timestamp = System.currentTimeMillis() / 1000L;
        paramsToSign.put("timestamp", timestamp);
        return new CloudinaryDTO(
                cloudinary.apiSignRequest(paramsToSign, cloudinary.config.apiSecret,
                SignatureAlgorithm.SHA256.ordinal())
        );
    }
    public void deleteImage(String imageId){
        try{
            cloudinary.uploader().destroy(imageId, ObjectUtils.emptyMap());
        } catch (Exception e){
            throw new RuntimeException("Unable to delete image", e);
        }
    }
}
