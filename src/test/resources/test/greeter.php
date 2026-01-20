<?php

namespace Test\Api;

// Client call example
class GreeterClient {
    public function greet() {
        $client = new \Test\Api\GreeterServiceClient('localhost:50051', []);

        $request = new HelloRequest();
        $request->setName('World');

        // Client call to SayHello
        list($response, $status) = $client->SayHello($request)->wait();

        // Client call to SayGoodbye
        $goodbyeRequest = new GoodbyeRequest();
        $goodbyeRequest->setName('World');
        list($goodbyeResponse, $status) = $client->SayGoodbye($goodbyeRequest)->wait();
    }
}
