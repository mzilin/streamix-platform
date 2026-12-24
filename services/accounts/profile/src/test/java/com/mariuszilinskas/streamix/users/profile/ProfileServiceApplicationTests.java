package com.mariuszilinskas.streamix.users.profile;

import com.mariuszilinskas.streamix.users.profile.config.AwsS3Config;
import com.mariuszilinskas.streamix.users.profile.consumer.KafkaConsumer;
import com.mariuszilinskas.streamix.users.profile.controller.AvatarController;
import com.mariuszilinskas.streamix.users.profile.controller.ProfileController;
import com.mariuszilinskas.streamix.users.profile.controller.admin.AvatarAdminController;
import com.mariuszilinskas.streamix.users.profile.repository.AvatarRepository;
import com.mariuszilinskas.streamix.users.profile.repository.ProfileRepository;
import com.mariuszilinskas.streamix.users.profile.service.AvatarService;
import com.mariuszilinskas.streamix.users.profile.service.ProfileService;
import com.mariuszilinskas.streamix.users.profile.service.S3Service;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertAll;

@SpringBootTest
class ProfileServiceApplicationTests {

    private final ApplicationContext context;

    @Autowired
    ProfileServiceApplicationTests(ApplicationContext context) {
        this.context = context;
    }

    @Test
    void wiresProfileServices() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AvatarService.class),
                () -> context.getBean(ProfileService.class),
                () -> context.getBean(S3Service.class),
                () -> context.getBean(AwsS3Config.class)
        );
    }

    @Test
    void wiresProfileRepositories() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AvatarRepository.class),
                () -> context.getBean(ProfileRepository.class)
        );
    }

    @Test
    void wiresProfileTransports() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AvatarAdminController.class),
                () -> context.getBean(AvatarController.class),
                () -> context.getBean(ProfileController.class),
                () -> context.getBean(KafkaConsumer.class)
        );
    }

}
