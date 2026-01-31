package com.mt.webcrypto.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;

public class StringDeserializer extends JsonDeserializer<String> {

    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        switch (p.currentToken()) {
            case VALUE_STRING:
                return p.getValueAsString();
            case VALUE_NULL:
                return null;
            case START_OBJECT:
                // Handle empty objects {} by returning null
                p.skipChildren();
                return null;
            default:
                return p.getValueAsString();
        }
    }
}
