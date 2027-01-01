package io.trellis.platform.erasure;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/** The platform's part of erasing an account. */
@AutoConfiguration
@ComponentScan(basePackages = "io.trellis.platform.erasure.persistence")
public class ErasureAutoConfiguration {}
