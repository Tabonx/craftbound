package com.craftbound.client.scene;

final class SceneFailure extends RuntimeException
{
    SceneFailure(String message)
    {
        super(message);
    }

    SceneFailure(String message, Throwable cause)
    {
        super(message, cause);
    }
}
