package school.sptech;


import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

public class Dev {

    private DataSource dev;

    public Dev() {

        DriverManagerDataSource driver = new DriverManagerDataSource();

        driver.setUrl("jdbc:mysql://3.225.152.15:3306/voltix");
        driver.setUsername("root"); // LEMBRAR DE MUDAR O USER
        driver.setPassword("c6ccd067ed0f0f67d068549e2bf8a84a96aa10a05be75f67c020a598f3805347"); // LEMBRAR DE MUDAR A SENHA
        driver.setDriverClassName("com.mysql.cj.jdbc.Driver");

        this.dev = driver;
    }

    public DataSource getConexao() {
        return this.dev;
    }
}