package main

import (
	"context"
	pb "test/api"
)

// GreeterServiceServer is the server implementation
type GreeterServiceServer struct {
	pb.UnimplementedGreeterServiceServer
}

// SayHello implements the SayHello RPC method
func (s *GreeterServiceServer) SayHello(ctx context.Context, req *pb.HelloRequest) (*pb.HelloResponse, error) {
	return &pb.HelloResponse{
		Message: "Hello, " + req.Name,
	}, nil
}

// SayGoodbye implements the SayGoodbye RPC method
func (s *GreeterServiceServer) SayGoodbye(ctx context.Context, req *pb.GoodbyeRequest) (*pb.GoodbyeResponse, error) {
	return &pb.GoodbyeResponse{
		Farewell: "Goodbye, " + req.Name,
	}, nil
}

// Client example
func callService() {
	client := pb.NewGreeterServiceClient(nil)

	// Client calls
	resp1, _ := client.SayHello(context.Background(), &pb.HelloRequest{Name: "World"})
	resp2, _ := client.SayGoodbye(context.Background(), &pb.GoodbyeRequest{Name: "World"})
}
