cmake_minimum_required(VERSION 3.22.1)
project(fixohex)

add_library(aim_engine SHARED aim_engine.cpp)
target_link_libraries(aim_engine log)