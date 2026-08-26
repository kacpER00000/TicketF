package org.ticketf_backend.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Configuration;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.CloudinaryDTO;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CloudinaryServiceTest {

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    @InjectMocks
    private CloudinaryService cloudinaryService;

    @BeforeEach
    public void setUp() {
        Configuration config = new Configuration();
        config.apiSecret = "test_api_secret";
        ReflectionTestUtils.setField(cloudinary, "config", config);
    }

    @Test
    public void shouldApiSignRequestSuccessfully() {
        when(cloudinary.apiSignRequest(anyMap(), eq("test_api_secret"), anyInt()))
                .thenReturn("signed_signature");

        CloudinaryDTO result = cloudinaryService.apiSignRequest();

        assertNotNull(result.getSignature());
        assertEquals("signed_signature", result.getSignature());
    }

    @Test
    public void shouldDeleteImageSuccessfully() throws Exception {
        String imageId = "sample_image_id";
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.destroy(eq(imageId), anyMap())).thenReturn(new HashMap<>());

        assertDoesNotThrow(() -> cloudinaryService.deleteImage(imageId));
        verify(uploader, times(1)).destroy(eq(imageId), anyMap());
    }

    @Test
    public void shouldThrowRuntimeExceptionWhenImageDeletionFails() throws Exception {
        String imageId = "invalid_image_id";
        when(cloudinary.uploader()).thenReturn(uploader);
        doThrow(new RuntimeException("Cloudinary API error")).when(uploader).destroy(eq(imageId), anyMap());

        assertThrows(RuntimeException.class, () -> cloudinaryService.deleteImage(imageId));
    }
}
