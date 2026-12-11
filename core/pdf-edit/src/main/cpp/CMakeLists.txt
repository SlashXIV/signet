cmake_minimum_required(VERSION 3.22)
project(signetedit C)
add_library(signetedit SHARED signetedit.c)
target_link_libraries(signetedit dl log)
# Pages de 16 Ko (Android 15+).
target_link_options(signetedit PRIVATE "-Wl,-z,max-page-size=16384")
