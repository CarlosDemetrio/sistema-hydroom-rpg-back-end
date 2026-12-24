package br.com.hydroom.rpg.fichacontrolador.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.convert.support.GenericConversionService;
import org.springframework.core.serializer.support.DeserializingConverter;
import org.springframework.core.serializer.support.SerializingConverter;

/**
 * Como a sessão é gravada no banco. Uma versão nova pode não conseguir ler o que a antiga gravou;
 * sem este cuidado a pessoa receberia 500 em tudo, até no login, por 30 dias.
 */
@Slf4j
@Configuration
public class SessaoConfig {

    /** O nome do bean é o que o Spring Session JDBC procura. */
    @Bean("springSessionConversionService")
    public ConversionService springSessionConversionService() {
        GenericConversionService conversao = new GenericConversionService();
        conversao.addConverter(Object.class, byte[].class, new SerializingConverter());
        conversao.addConverter(byte[].class, Object.class, lerOuDescartar(getClass().getClassLoader()));
        return conversao;
    }

    /** O que não se consegue ler é como se não existisse: a sessão fica sem login. */
    private static Converter<byte[], Object> lerOuDescartar(ClassLoader carregador) {
        DeserializingConverter ler = new DeserializingConverter(carregador);
        return bytes -> {
            try {
                return ler.convert(bytes);
            } catch (RuntimeException | LinkageError e) {
                log.warn("Dado de sessão ilegível, ignorado: {}", e.getClass().getSimpleName());
                return null;
            }
        };
    }
}
