package io.jvmdebate;

@FunctionalInterface
public interface AIProvider {

    String generate(String prompt) throws Exception;

}