package br.com.hydroom.rpg.fichacontrolador.config;

import io.modelcontextprotocol.spec.McpError;
import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/**
 * A biblioteca responde a pedido malformado com a própria exceção, que viraria JSON inteira, com o rastro de
 * pilha. Vai só o erro do protocolo: código e mensagem.
 */
@JacksonComponent
public class ErroMcpSerializer extends ValueSerializer<McpError> {

    @Override
    public void serialize(McpError erro, JsonGenerator json, SerializationContext contexto) {
        json.writeStartObject();
        json.writeStringProperty("jsonrpc", "2.0");
        json.writeNullProperty("id");
        json.writeObjectPropertyStart("error");
        json.writeNumberProperty("code", erro.getJsonRpcError().code());
        json.writeStringProperty("message", erro.getJsonRpcError().message());
        json.writeEndObject();
        json.writeEndObject();
    }
}
