cmake_minimum_required(VERSION 3.22.1)
project(wizarddj_mp3)

find_package(lame REQUIRED CONFIG)

add_library(wizarddj_mp3 SHARED lame_jni.cpp)
target_link_libraries(wizarddj_mp3 PRIVATE lame::libmp3lame.so)
