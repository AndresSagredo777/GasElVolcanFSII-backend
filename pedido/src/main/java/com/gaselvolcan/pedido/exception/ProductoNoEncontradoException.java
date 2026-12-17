package com.gaselvolcan.pedido.exception;

public class ProductoNoEncontradoException extends RuntimeException {
    public ProductoNoEncontradoException() {
        super("Uno de los productos del pedido no existe");
    }
}
