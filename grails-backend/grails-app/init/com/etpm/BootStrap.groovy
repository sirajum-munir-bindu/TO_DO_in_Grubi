package com.etpm

import com.etpm.config.BootstrapSeeder
import groovy.transform.CompileStatic
import org.springframework.beans.factory.annotation.Autowired

@CompileStatic
class BootStrap {

    @Autowired
    BootstrapSeeder bootstrapSeeder

    Closure init = { servletContext ->
        bootstrapSeeder.seedIfEnabled()
    }

    Closure destroy = {
    }
}
